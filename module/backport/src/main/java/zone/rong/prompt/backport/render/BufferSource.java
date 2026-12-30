/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Collects geometry per {@link RenderType} and draws each type once, in order.
 *
 * <p>This is the piece that pays for itself on 1.12.2. A block entity renderer there issues its own
 * draw calls, so a field of a hundred cogwheels is a hundred state changes and a hundred uploads.
 * Batching per type turns that into one per type for the whole frame, which is what modern
 * Minecraft gets by default and 1.12.2 never did.
 *
 * <p>Not thread safe, and not meant to be. One instance per render thread, reused across frames.
 */
@SideOnly(Side.CLIENT)
public final class BufferSource implements MultiBufferSource {

    /**
     * Vertices this source has uploaded since launch. Only read by the in-world self-check, which
     * has no other way to tell a drawn batch from a batch that was silently empty.
     */
    public static long verticesDrawn;

    private static final Comparator<Batch> DRAW_ORDER =
        Comparator.<Batch>comparingInt(batch -> batch.type.order()).thenComparing(batch -> batch.type.name());

    private final WorldVertexBufferUploader uploader = new WorldVertexBufferUploader();
    private final Map<RenderType, Batch> batches = new Object2ObjectLinkedOpenHashMap<>();
    private final List<Batch> ordered = new ArrayList<>();
    private final Function<RenderType, Batch> newBatch = Batch::new;

    private double sortX;
    private double sortY;
    private double sortZ;

    /**
     * Where a depth-sorted type sorts from, which is the camera. Only read by types built with
     * {@code sortOnUpload}.
     */
    public void setSortOrigin(double x, double y, double z) {
        this.sortX = x;
        this.sortY = y;
        this.sortZ = z;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        Batch batch = this.batches.computeIfAbsent(type, this.newBatch);
        batch.begin();
        return batch.consumer;
    }

    /**
     * Draws everything collected since the last call, lowest {@link RenderType#order()} first so
     * translucent geometry lands after what shows through it.
     */
    public void endBatch() {
        if (this.batches.isEmpty()) {
            return;
        }
        this.ordered.clear();
        this.ordered.addAll(this.batches.values());
        this.ordered.sort(DRAW_ORDER);
        for (Batch batch : this.ordered) {
            batch.draw();
        }
    }

    /**
     * Draws the types that do not blend and leaves the rest for {@link #endBatch()}. Solid geometry
     * has to be down before the world's water and glass, which hide whatever is drawn behind them
     * afterwards.
     */
    public void endSolidBatches() {
        for (Batch batch : this.batches.values()) {
            if (batch.type.blend() == RenderType.Blend.OFF) {
                batch.draw();
            }
        }
    }

    /**
     * Draws one type now. Needed when a renderer has to interleave with something outside this
     * source, and otherwise a pessimisation.
     */
    public void endBatch(RenderType type) {
        Batch batch = this.batches.get(type);
        if (batch != null) {
            batch.draw();
        }
    }

    private final class Batch {

        private final RenderType type;
        private final BufferBuilder builder;
        private final BufferBuilderConsumer consumer;
        private boolean drawing;

        private Batch(RenderType type) {
            this.type = type;
            this.builder = new BufferBuilder(type.bufferSize());
            // Begun here so the consumer can read the format, and marked as drawing so the first
            // getBuffer does not begin a second time, which BufferBuilder rejects outright.
            this.builder.begin(type.mode(), type.format());
            this.drawing = true;
            this.consumer = new BufferBuilderConsumer(this.builder, type.instancingTexture());
        }

        private void begin() {
            if (!this.drawing) {
                // A drawn builder is reset and no longer building, so it has to be reopened.
                this.builder.begin(this.type.mode(), this.type.format());
                this.drawing = true;
            }
        }

        private void draw() {
            if (!this.drawing) {
                return;
            }
            this.drawing = false;
            this.consumer.flush();
            if (this.builder.getVertexCount() == 0) {
                this.builder.finishDrawing();
                this.builder.reset();
                return;
            }
            if (this.type.sortOnUpload()) {
                this.builder.sortVertexData((float) BufferSource.this.sortX,
                    (float) BufferSource.this.sortY, (float) BufferSource.this.sortZ);
            }
            verticesDrawn += this.builder.getVertexCount();
            this.builder.finishDrawing();
            this.type.setupState();
            BufferSource.this.uploader.draw(this.builder);
            this.type.clearState();
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Writes vertices into a 1.12.2 {@link BufferBuilder}.
 *
 * <p>{@code BufferBuilder} advances through its format one element per call, so elements have to
 * be written in exactly the declared order and none may be skipped. A caller that sets attributes
 * in some other order, which modern code is free to do, would corrupt the buffer. So a vertex is
 * staged here and written out in format order when the next one starts, or when the batch ends.
 */
@SideOnly(Side.CLIENT)
public final class BufferBuilderConsumer implements VertexConsumer {

    private final BufferBuilder builder;
    private final VertexFormat format;

    private boolean pending;
    private float x;
    private float y;
    private float z;
    private int red = 0xFF;
    private int green = 0xFF;
    private int blue = 0xFF;
    private int alpha = 0xFF;
    private float u;
    private float v;
    private int light;
    private int overlay;
    private float normalX;
    private float normalY = 1.0F;
    private float normalZ;

    private final ResourceLocation instancingTexture;

    public BufferBuilderConsumer(BufferBuilder builder) {
        this(builder, null);
    }

    BufferBuilderConsumer(BufferBuilder builder, @Nullable ResourceLocation instancingTexture) {
        this.builder = builder;
        this.format = builder.getVertexFormat();
        this.instancingTexture = instancingTexture;
    }

    @Override
    public @Nullable ResourceLocation instancingTexture() {
        return this.instancingTexture;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        this.flush();
        this.x = x;
        this.y = y;
        this.z = z;
        this.red = 0xFF;
        this.green = 0xFF;
        this.blue = 0xFF;
        this.alpha = 0xFF;
        this.u = 0.0F;
        this.v = 0.0F;
        this.light = 0;
        this.overlay = 0;
        this.normalX = 0.0F;
        this.normalY = 1.0F;
        this.normalZ = 0.0F;
        this.pending = true;
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    @Override
    public VertexConsumer setOverlay(int packedOverlay) {
        this.overlay = packedOverlay;
        return this;
    }

    @Override
    public VertexConsumer setLight(int packedLight) {
        this.light = packedLight;
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        this.normalX = x;
        this.normalY = y;
        this.normalZ = z;
        return this;
    }

    /**
     * Appends whole vertices already laid out as {@code layout}, which skips the per element
     * writes. Returns false when this buffer takes another format.
     */
    boolean append(VertexFormat layout, int[] vertexData) {
        if (!this.format.equals(layout)) {
            return false;
        }
        this.flush();
        this.builder.addVertexData(vertexData);
        return true;
    }

    /**
     * Writes any staged vertex. Called for you when the next vertex starts, and has to be called
     * once more before the buffer is drawn.
     */
    public void flush() {
        if (!this.pending) {
            return;
        }
        this.pending = false;
        for (VertexFormatElement element : this.format.getElements()) {
            switch (element.getUsage()) {
                case POSITION -> this.builder.pos(this.x, this.y, this.z);
                case COLOR -> this.builder.color(this.red, this.green, this.blue, this.alpha);
                case NORMAL -> this.builder.normal(this.normalX, this.normalY, this.normalZ);
                case UV -> this.writeUv(element.getIndex());
                case PADDING -> { } // BufferBuilder skips padding on its own
                default -> throw new IllegalStateException("Unsupported element " + element);
            }
        }
        this.builder.endVertex();
    }

    /**
     * UV slot 0 is the texture, 1 is the lightmap and 2 is the overlay, which is the numbering
     * both 1.12.2 and modern versions use.
     *
     * <p>The lightmap and overlay elements are packed shorts, and {@code lightmap} is the writer
     * that handles that, which is why it is used for both rather than {@code tex}.
     */
    private void writeUv(int index) {
        switch (index) {
            case 0 -> this.builder.tex(this.u, this.v);
            case 1 -> this.builder.lightmap(this.light >> 16 & 0xFFFF, this.light & 0xFFFF);
            case 2 -> this.builder.lightmap(this.overlay >> 16 & 0xFFFF, this.overlay & 0xFFFF);
            default -> throw new IllegalStateException("Unsupported UV slot " + index);
        }
    }
}

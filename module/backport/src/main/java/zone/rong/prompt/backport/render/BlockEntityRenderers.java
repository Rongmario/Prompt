/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Registers {@link BlockEntityRenderer}s and owns the shared pose stack and buffer source they
 * draw into.
 *
 * <p>Every renderer accumulates into one {@link BufferSource}, and {@link #flush} draws it. Call
 * {@code flush} once per frame, after block entities have rendered, which on 1.12.2 means from
 * {@code RenderWorldLastEvent}. Flushing per block entity would throw away the batching this
 * exists for.
 *
 * <p>The event subscription is deliberately not here. A library that silently registers a render
 * hook is a library you cannot reason about, so the mod wires it.
 */
@SideOnly(Side.CLIENT)
public final class BlockEntityRenderers {

    private static final PoseStack POSE = new PoseStack();
    private static final BufferSource BUFFERS = new BufferSource();

    private static final Map<Class<?>, BlockEntityRenderer<?>> RENDERERS = new HashMap<>();

    private BlockEntityRenderers() {}

    /**
     * The renderer may be typed to a supertype, so one renderer can serve several block entity
     * classes, which is how a shared base is drawn.
     */
    public static <T extends TileEntity> void register(Class<T> type, BlockEntityRenderer<? super T> renderer) {
        RENDERERS.put(type, renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(type, new Adapter<>(renderer));
    }

    /**
     * The renderer registered for a block entity, or null when it has none here.
     *
     * <p>For drawing a block entity somewhere other than where the world put it, such as inside a
     * moving structure. Going through the vanilla dispatcher instead would reach renderers that set
     * their own GL state and draw immediately, which would break the batch.
     */
    @SuppressWarnings("unchecked")
    public static <T extends TileEntity> @Nullable BlockEntityRenderer<T> rendererFor(T blockEntity) {
        for (Class<?> type = blockEntity.getClass(); type != null; type = type.getSuperclass()) {
            BlockEntityRenderer<?> renderer = RENDERERS.get(type);
            if (renderer != null) {
                return (BlockEntityRenderer<T>) renderer;
            }
        }
        return null;
    }

    /**
     * The stack every registered renderer draws under. Exposed so render code that nests one of
     * them, such as a moving structure, can push its own transform first.
     */
    /** Every block entity class a renderer is bound to. */
    @SuppressWarnings("unchecked")
    public static Set<Class<? extends TileEntity>> types() {
        return (Set<Class<? extends TileEntity>>) (Set<?>) Collections.unmodifiableSet(RENDERERS.keySet());
    }

    public static PoseStack pose() {
        return POSE;
    }

    /**
     * The buffer source every registered renderer writes into. Exposed so other render code can
     * join the same batch rather than opening its own.
     */
    public static BufferSource buffers() {
        return BUFFERS;
    }

    /**
     * Draws everything the frame's renderers accumulated.
     *
     * @param cameraX the camera position, which depth-sorted render types sort from
     */
    public static void flush(double cameraX, double cameraY, double cameraZ) {
        BUFFERS.setSortOrigin(cameraX, cameraY, cameraZ);
        BUFFERS.endBatch();
    }

    /**
     * Bridges 1.12.2's camera-relative, GL-state-driven call into the modern signature.
     *
     * <p>1.12.2 hands the renderer the block's position relative to the camera and expects it to
     * draw immediately under the current matrix. The pose is translated by that offset and the
     * geometry is written in camera-relative space, which is also the space the matrix is in when
     * {@link BlockEntityRenderers#flush} runs, so deferring the draw is safe.
     */
    private static final class Adapter<T extends TileEntity> extends TileEntitySpecialRenderer<T> {

        private final BlockEntityRenderer<? super T> renderer;

        private Adapter(BlockEntityRenderer<? super T> renderer) {
            this.renderer = renderer;
        }

        @Override
        public void render(T blockEntity, double x, double y, double z, float partialTicks,
                           int destroyStage, float alpha) {
            POSE.pushPose();
            POSE.translate(x, y, z);
            InstancedModels.begin(blockEntity, x, y, z);
            this.renderer.render(blockEntity, partialTicks, POSE, BUFFERS,
                this.packedLight(blockEntity), OverlayTexture.NO_OVERLAY);
            InstancedModels.end();
            POSE.popPose();
        }

        @Override
        public boolean isGlobalRenderer(T blockEntity) {
            return this.renderer.shouldRenderOffScreen(blockEntity);
        }

        /**
         * Sky and block light at the block, in the {@code sky << 20 | block << 4} packing both
         * 1.12.2 and modern versions use.
         */
        private int packedLight(T blockEntity) {
            if (blockEntity.getWorld() == null) {
                return 0;
            }
            BlockPos pos = blockEntity.getPos();
            return blockEntity.getWorld().getCombinedLight(pos, 0);
        }
    }
}

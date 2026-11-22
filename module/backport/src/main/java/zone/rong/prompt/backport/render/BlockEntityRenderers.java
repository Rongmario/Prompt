/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.render;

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

    private BlockEntityRenderers() {}

    /**
     * The renderer may be typed to a supertype, so one renderer can serve several block entity
     * classes, which is how a shared base is drawn.
     */
    public static <T extends TileEntity> void register(Class<T> type, BlockEntityRenderer<? super T> renderer) {
        ClientRegistry.bindTileEntitySpecialRenderer(type, new Adapter<>(renderer));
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
            this.renderer.render(blockEntity, partialTicks, POSE, BUFFERS,
                this.packedLight(blockEntity), OverlayTexture.NO_OVERLAY);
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

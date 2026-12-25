/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Registers {@link EntityRenderer}s into the same batch {@link BlockEntityRenderers} flushes, so
 * entity and block entity geometry sharing a render type still share a draw call.
 */
@SideOnly(Side.CLIENT)
public final class EntityRenderers {

    private EntityRenderers() {}

    public static <T extends Entity> void register(Class<T> type, EntityRenderer<? super T> renderer) {
        RenderingRegistry.registerEntityRenderingHandler(type,
            manager -> new Adapter<>(manager, renderer));
    }

    /**
     * 1.12.2 hands the renderer the entity's position relative to the camera and expects a draw
     * under the current matrix. The geometry is written camera-relative instead, which is the space
     * {@link BlockEntityRenderers#flush} draws in.
     *
     * <p>The pose is {@link BlockEntityRenderers}' own, so an entity renderer that nests a block
     * entity renderer composes with it rather than against a second stack.
     */
    private static final class Adapter<T extends Entity> extends Render<T> {

        private final EntityRenderer<? super T> renderer;

        private Adapter(RenderManager manager, EntityRenderer<? super T> renderer) {
            super(manager);
            this.renderer = renderer;
        }

        @Override
        public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
            if (!this.renderer.shouldRender(entity)) {
                return;
            }
            PoseStack pose = BlockEntityRenderers.pose();
            pose.pushPose();
            pose.translate(x, y, z);
            this.renderer.render(entity, yaw, partialTicks, pose, BlockEntityRenderers.buffers(),
                this.packedLight(entity));
            pose.popPose();
        }

        /** Sky and block light where the entity is, in the {@code sky << 20 | block << 4} packing. */
        private int packedLight(T entity) {
            BlockPos pos = new BlockPos(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);
            return entity.world.getCombinedLight(pos, 0);
        }

        @Override
        protected ResourceLocation getEntityTexture(T entity) {
            // The render type binds its own texture when the batch is drawn.
            return null;
        }
    }
}

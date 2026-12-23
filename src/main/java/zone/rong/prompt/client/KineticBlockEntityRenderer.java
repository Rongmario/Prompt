/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Draws a quad turning at the component's own speed.
 *
 * <p>Placeholder geometry. Create re-emits the block's baked model, which needs the captured-model
 * buffer from stage 2b. Until then this makes a network's speed and direction visible, which is
 * what verifying the propagator needs, and it exercises the whole backport render path.
 */
@SideOnly(Side.CLIENT)
public final class KineticBlockEntityRenderer extends BlockEntityRenderer<KineticBlockEntity> {

    @Override
    public void render(KineticBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float speed = blockEntity.getSpeed();
        if (speed == 0) {
            return;
        }

        EnumFacing.Axis axis = blockEntity.getBlockState().getBlock() instanceof IRotate rotate
            ? rotate.getRotationAxis(blockEntity.getBlockState())
            : EnumFacing.Axis.Y;

        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.CUTOUT_LIT);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(spin(axis, angle(blockEntity, partialTick, speed)));

        quad(consumer, pose, -0.3F, 0.3F, packedLight, packedOverlay);
        // The back face, because the render type does not disable culling.
        quad(consumer, pose, 0.3F, -0.3F, packedLight, packedOverlay);

        pose.popPose();
    }

    /**
     * Create's own conversion: three tenths of a degree per tick per unit of speed.
     */
    public static float angle(KineticBlockEntity blockEntity, float partialTick, float speed) {
        return (float) (AnimationTickHolder.getRenderTime(partialTick) * speed * 3.0D / 10.0D % 360.0D);
    }

    public static Quaternionf spin(EnumFacing.Axis axis, float degrees) {
        float radians = (float) Math.toRadians(degrees);
        return switch (axis) {
            case X -> new Quaternionf().rotateX(radians);
            case Y -> new Quaternionf().rotateY(radians);
            case Z -> new Quaternionf().rotateZ(radians);
        };
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, float from, float to,
                             int packedLight, int packedOverlay) {
        vertex(consumer, pose, from, -0.3F, 0.0F, 0.0F, 1.0F, packedLight, packedOverlay);
        vertex(consumer, pose, to, -0.3F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        vertex(consumer, pose, to, 0.3F, 0.0F, 1.0F, 0.0F, packedLight, packedOverlay);
        vertex(consumer, pose, from, 0.3F, 0.0F, 0.0F, 0.0F, packedLight, packedOverlay);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, float x, float y, float z,
                               float u, float v, int packedLight, int packedOverlay) {
        consumer.addVertex(pose.last(), x, y, z)
            .setColor(0xFF, 0xFF, 0xFF, 0xFF)
            .setUv(u, v)
            .setOverlay(packedOverlay)
            .setLight(packedLight)
            .setNormal(pose.last(), 0.0F, 0.0F, 1.0F);
    }
}

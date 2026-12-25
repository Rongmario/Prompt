/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.press.MechanicalPressBlockEntity;
import zone.rong.prompt.content.kinetics.press.PressingBehaviour;

/**
 * Draws the shaft the housing model leaves out, and the head on its way down.
 */
@SideOnly(Side.CLIENT)
public final class MechanicalPressRenderer extends BlockEntityRenderer<MechanicalPressBlockEntity> {

    @Override
    public void render(MechanicalPressBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float speed = blockEntity.getSpeed();

        if (speed != 0) {
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(KineticBlockEntityRenderer.spin(facing.getAxis(),
                KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
            // The housing model leaves the shaft out and the shaft model stands on Y, so it is
            // laid onto the press's own axis before it is spun.
            pose.mulPose(KineticBlockEntityRenderer.spin(
                facing.getAxis() == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X, 90.0F));
            pose.translate(-0.5F, -0.5F, -0.5F);
            ModelBuffer.emit(AllPartialModels.SHAFT.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }

        PressingBehaviour pressing = blockEntity.getPressingBehaviour();
        float offset = pressing.getRenderedHeadOffset(partialTick) * pressing.mode.headOffset;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.Y, horizontalAngle(facing)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(0.0F, -offset, 0.0F);
        ModelBuffer.emit(AllPartialModels.MECHANICAL_PRESS_HEAD.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }

    /**
     * Catnip's own figure, which the head model was authored against.
     */
    private static float horizontalAngle(EnumFacing facing) {
        float angle = facing.getHorizontalAngle();
        return facing.getAxis() == EnumFacing.Axis.X ? -angle : angle;
    }

    @Override
    public boolean shouldRenderOffScreen(MechanicalPressBlockEntity blockEntity) {
        return true;
    }
}

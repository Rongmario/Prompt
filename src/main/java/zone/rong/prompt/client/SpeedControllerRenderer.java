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
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;

/**
 * The shaft through the block, and the bracket that holds a cogwheel overhead.
 */
@SideOnly(Side.CLIENT)
public final class SpeedControllerRenderer extends BlockEntityRenderer<SpeedControllerBlockEntity> {

    @Override
    public void render(SpeedControllerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing.Axis axis = blockEntity.getBlockState().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
        float speed = blockEntity.getSpeed();

        if (speed != 0) {
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(KineticBlockEntityRenderer.spin(axis,
                KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
            // The shaft model stands on Y, so it is laid onto the controller's axis first.
            pose.mulPose(KineticBlockEntityRenderer.spin(
                axis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X, 90.0F));
            pose.translate(-0.5F, -0.5F, -0.5F);
            ModelBuffer.emit(AllPartialModels.SHAFT.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }

        if (!blockEntity.hasBracket) {
            return;
        }

        pose.pushPose();
        pose.translate(0.0F, 1.0F, 0.0F);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.Y,
            axis == EnumFacing.Axis.X ? 180.0F : 90.0F));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.SPEED_CONTROLLER_BRACKET.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SpeedControllerBlockEntity blockEntity) {
        return true;
    }
}

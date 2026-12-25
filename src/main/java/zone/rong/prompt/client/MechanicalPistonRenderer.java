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
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * The shaft the piston's housing model leaves out. The extension itself is real blocks or a
 * contraption, never drawn from here.
 */
@SideOnly(Side.CLIENT)
public final class MechanicalPistonRenderer extends BlockEntityRenderer<MechanicalPistonBlockEntity> {

    @Override
    public void render(MechanicalPistonBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float speed = blockEntity.getSpeed();
        if (speed == 0) {
            return;
        }

        EnumFacing.Axis axis = ((IRotate) blockEntity.getBlockState().getBlock())
            .getRotationAxis(blockEntity.getBlockState());

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(axis,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
        // The shaft model stands on Y, so it is laid onto the piston's own axis first.
        if (axis != EnumFacing.Axis.Y) {
            pose.mulPose(KineticBlockEntityRenderer.spin(
                axis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X, 90.0F));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.SHAFT.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}

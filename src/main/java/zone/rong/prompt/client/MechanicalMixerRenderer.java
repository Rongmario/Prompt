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
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;

/**
 * The cogwheel on top, the pole, and the head on the end of it.
 */
@SideOnly(Side.CLIENT)
public final class MechanicalMixerRenderer extends BlockEntityRenderer<MechanicalMixerBlockEntity> {

    @Override
    public void render(MechanicalMixerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.Y,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed())));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.SHAFTLESS_COGWHEEL.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();

        float offset = blockEntity.getRenderedHeadOffset(partialTick);

        pose.pushPose();
        pose.translate(0.0F, -offset, 0.0F);
        ModelBuffer.emit(AllPartialModels.MECHANICAL_MIXER_POLE.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();

        float headSpeed = blockEntity.getRenderedHeadRotationSpeed(partialTick);

        pose.pushPose();
        pose.translate(0.0F, -offset, 0.0F);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.Y,
            KineticBlockEntityRenderer.angle(partialTick, headSpeed)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.MECHANICAL_MIXER_HEAD.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(MechanicalMixerBlockEntity blockEntity) {
        // The head hangs a block and a half below the mixer's own block.
        return true;
    }
}

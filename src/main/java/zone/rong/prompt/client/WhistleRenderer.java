/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * Lifts and shakes the mouth of a sounding whistle. The rest is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public class WhistleRenderer extends BlockEntityRenderer<WhistleBlockEntity> {

    @Override
    public void render(WhistleBlockEntity whistle, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = whistle.getBlockState();
        if (!(state.getBlock() instanceof WhistleBlock)) {
            return;
        }
        WhistleBlock.WhistleSize size = whistle.getSize();
        float offset = whistle.animation.getValue(partialTick);
        if (whistle.animation.getChaseTarget() > 0 && whistle.animation.getValue() > 0.5F) {
            float wiggle = (AnimationTickHolder.getTicks() + partialTick) / 8.0F;
            offset -= (float) Math.sin(wiggle * (2 * Math.PI) * (4 - size.ordinal())) / 16.0F;
        }
        pose.pushPose();
        pose.translate(0.5F, offset * 4 / 16.0F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(state.getValue(WhistleBlock.FACING)))));
        pose.translate(-0.5F, 0.0F, -0.5F);
        ModelBuffer.emit((switch (size) {
                case SMALL -> AllPartialModels.WHISTLE_MOUTH_SMALL;
                case MEDIUM -> AllPartialModels.WHISTLE_MOUTH_MEDIUM;
                case LARGE -> AllPartialModels.WHISTLE_MOUTH_LARGE;
            }).get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}

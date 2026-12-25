/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The glue head on its stalk. The housing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class StickerRenderer extends BlockEntityRenderer<StickerBlockEntity> {

    /** How far the head travels when fully extended, in blocks. */
    private static final float REACH = 4.0F / 16.0F;

    @Override
    public void render(StickerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(StickerBlock.FACING);
        float offset = blockEntity.piston.getValue(partialTick);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateX(AngleHelper.rad(AngleHelper.verticalAngle(facing) + 90.0F)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        // Eased, so the head slows as it meets the block it is sticking to.
        pose.translate(0.0F, offset * offset * REACH, 0.0F);
        ModelBuffer.emit(AllPartialModels.STICKER_HEAD.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}

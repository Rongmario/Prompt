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
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlock;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The lid and the two drawers. The body is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class ToolboxRenderer extends BlockEntityRenderer<ToolboxBlockEntity> {

    @Override
    public void render(ToolboxBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(ToolboxBlock.FACING).getOpposite();
        float lidAngle = blockEntity.lid.getValue(partialTick);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(-AngleHelper.horizontalAngle(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);

        pose.pushPose();
        // The lid swings about the hinge along its back edge.
        pose.translate(0.0F, 6.0F / 16.0F, 12.0F / 16.0F);
        pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(135.0F * lidAngle)));
        pose.translate(0.0F, -6.0F / 16.0F, -12.0F / 16.0F);
        ModelBuffer.emit(AllPartialModels.TOOLBOX_LIDS.get(blockEntity.getColor()).get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();

        for (int drawer = 0; drawer < 2; drawer++) {
            pose.pushPose();
            pose.translate(0.0F, drawer / 8.0F,
                -lidAngle * 0.175F * (2 - drawer));
            ModelBuffer.emit(AllPartialModels.TOOLBOX_DRAWER.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }

        pose.popPose();
    }
}

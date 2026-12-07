/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.drill.DrillBlockEntity;

/**
 * The spinning head. The housing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class DrillRenderer extends BlockEntityRenderer<DrillBlockEntity> {

    @Override
    public void render(DrillBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(DirectionalKineticBlock.FACING);
        float angle = KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed());

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(DeployerRenderer.aim(facing));
        pose.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(angle)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.DRILL_HEAD.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}

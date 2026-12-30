/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.millstone.MillstoneBlockEntity;

/**
 * The cog inside the millstone's housing. The housing itself is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class MillstoneRenderer extends BlockEntityRenderer<MillstoneBlockEntity> {

    @Override
    public void render(MillstoneBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float speed = blockEntity.getSpeed();
        if (speed == 0) {
            return;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.Y,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.MILLSTONE_COG.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }

    /** What a visual draws in place of this renderer. */
    public static void parts(MillstoneBlockEntity blockEntity, IBlockState state, KineticParts parts) {
        float speed = blockEntity.getSpeed();
        if (speed != 0) {
            parts.turning(SuperByteBufferCache.partial(AllPartialModels.MILLSTONE_COG), EnumFacing.Axis.Y, speed,
                KineticBlockEntityRenderer.angleOffset(blockEntity, EnumFacing.Axis.Y));
        }
    }
}

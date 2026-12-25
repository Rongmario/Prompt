/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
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

        SuperByteBufferCache.partialFacing(AllPartialModels.DRILL_HEAD, facing)
            .rotateCentered((float) Math.toRadians(angle), facing.getAxis())
            .light(packedLight)
            .overlay(packedOverlay)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
    }
}

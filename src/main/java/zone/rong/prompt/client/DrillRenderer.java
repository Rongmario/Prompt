/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.drill.DrillBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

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

        draw(facing, angle, pose, buffer, packedLight, packedOverlay);
    }

    /** What a visual draws in place of this renderer. */
    public static void parts(DrillBlockEntity blockEntity, IBlockState state, KineticParts parts) {
        EnumFacing facing = state.getValue(DirectionalKineticBlock.FACING);
        parts.turning(SuperByteBufferCache.partialFacing(AllPartialModels.DRILL_HEAD, facing), facing.getAxis(),
            blockEntity.getSpeed(), KineticBlockEntityRenderer.angleOffset(blockEntity, facing.getAxis()));
    }

    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           float partialTick, int packedLight) {
        EnumFacing facing = context.state.getValue(DirectionalKineticBlock.FACING);
        float speed = context.contraption.stalled
            || !VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite())
            ? context.getAnimationSpeed() : 0;
        float angle = (float) (AnimationTickHolder.getRenderTime(partialTick) / 20.0D * speed % 360.0D);
        draw(facing, angle * facing.getAxisDirection().getOffset(), pose, buffer, packedLight, 0);
    }

    private static void draw(EnumFacing facing, float angle, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        SuperByteBufferCache.partialFacing(AllPartialModels.DRILL_HEAD, facing)
            .rotateCentered((float) Math.toRadians(angle), facing.getAxis())
            .light(packedLight)
            .overlay(packedOverlay)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
    }
}

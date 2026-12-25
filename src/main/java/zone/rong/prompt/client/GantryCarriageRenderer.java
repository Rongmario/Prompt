/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The carriage's shaft, and the pair of cogs that ride the gantry shaft under it. */
@SideOnly(Side.CLIENT)
public final class GantryCarriageRenderer extends ShaftRenderer<GantryCarriageBlockEntity> {

    /** How far below the middle of the carriage its cogs are centred. */
    private static final float COG_DROP = 9 / 16.0F;

    @Override
    protected void renderSafe(GantryCarriageBlockEntity blockEntity, IBlockState state,
                              float partialTick, PoseStack pose, VertexConsumer consumer,
                              int packedLight) {
        super.renderSafe(blockEntity, state, partialTick, pose, consumer, packedLight);

        EnumFacing facing = state.getValue(GantryCarriageBlock.FACING);
        boolean alongFirst = state.getValue(GantryCarriageBlock.AXIS_ALONG_FIRST_COORDINATE);
        EnumFacing.Axis gantryAxis = GantryCarriageBlock.getValidGantryShaftAxis(state);

        // Half a turn of the shaft moves the cogs a quarter.
        BlockPos pos = blockEntity.getPos();
        float angle = angle(partialTick, blockEntity.getSpeed() / 2) + staggerOffset(
            facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? pos
                : pos.offset(facing.getOpposite()), axisOf(state));
        if (gantryAxis == EnumFacing.Axis.X && facing == EnumFacing.UP
            || gantryAxis == EnumFacing.Axis.Y
                && (facing == EnumFacing.NORTH || facing == EnumFacing.EAST)) {
            angle = -angle;
        }

        float tilt = switch (facing) {
            case UP -> 0;
            case DOWN -> 180;
            default -> 90;
        };
        SuperByteBufferCache.partial(AllPartialModels.GANTRY_COGS)
            .translate(0.5F, 0.5F, 0.5F)
            .rotate(new Quaternionf()
                .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
                .rotateX(AngleHelper.rad(tilt))
                .rotateY(AngleHelper.rad(
                    alongFirst ^ facing.getAxis() == EnumFacing.Axis.X ? 0 : 90)))
            .translate(0, -COG_DROP, 0)
            .rotate(AngleHelper.rad(-angle), EnumFacing.Axis.X)
            .translate(0, COG_DROP, 0)
            .translate(-0.5F, -0.5F, -0.5F)
            .light(packedLight)
            .renderInto(pose, consumer);
    }
}

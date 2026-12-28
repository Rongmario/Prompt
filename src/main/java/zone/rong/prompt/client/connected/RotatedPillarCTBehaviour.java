/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.decoration.palettes.LayeredBlock;

/**
 * A pillar lies along its axis. Two columns only join side by side when they start and end level.
 */
@SideOnly(Side.CLIENT)
public class RotatedPillarCTBehaviour extends HorizontalCTBehaviour {

    public RotatedPillarCTBehaviour(CTShift side, CTShift end) {
        super(side, end);
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        return super.getShift(state,
            face.getAxis() == state.getValue(LayeredBlock.AXIS) ? EnumFacing.UP : EnumFacing.SOUTH);
    }

    @Override
    protected boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                                 BlockPos otherPos, EnumFacing face, @Nullable EnumFacing sideways,
                                 @Nullable EnumFacing vertical) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        if (state.getBlock() != other.getBlock() || other.getValue(LayeredBlock.AXIS) != axis
            || axis == face.getAxis() && this.isBeingBlocked(state, world, pos, otherPos, face)) {
            return false;
        }
        if (sideways != null && sideways.getAxis() != axis && !level(state, world, pos, sideways)) {
            return false;
        }
        return vertical == null || vertical.getAxis() == axis
            || level(state, world, pos, vertical) && level(state, world, otherPos, vertical.getOpposite());
    }

    /** Whether the column here and the one beside it span the same blocks. */
    private static boolean level(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing beside) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        for (EnumFacing.AxisDirection direction : EnumFacing.AxisDirection.values()) {
            EnumFacing along = EnumFacing.getFacingFromAxis(direction, axis);
            BlockPos current = pos;
            for (int step = 0; step < 256; step++) {
                boolean here = step == 0 || column(state, world, current);
                boolean there = column(state, world, current.offset(beside));
                if (!here && !there) {
                    break;
                }
                if (!here || !there) {
                    return false;
                }
                current = current.offset(along);
            }
        }
        return true;
    }

    private static boolean column(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState other = world.getBlockState(pos);
        return other.getBlock() == state.getBlock()
            && other.getValue(LayeredBlock.AXIS) == state.getValue(LayeredBlock.AXIS);
    }

    @Override
    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        if (axis == EnumFacing.Axis.X) {
            return face.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE && face.getAxis() != axis;
        }
        return axis == EnumFacing.Axis.Z && face != EnumFacing.NORTH
            && face.getAxisDirection() != EnumFacing.AxisDirection.POSITIVE;
    }

    @Override
    protected boolean reverseUVsVertically(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        if (axis == EnumFacing.Axis.X && face == EnumFacing.NORTH
            || axis == EnumFacing.Axis.Z && face == EnumFacing.WEST) {
            return false;
        }
        return super.reverseUVsVertically(state, face);
    }

    @Override
    protected EnumFacing up(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        boolean alongX = axis == EnumFacing.Axis.X;
        if (axis == EnumFacing.Axis.Y) {
            return super.up(state, face);
        }
        if (face.getAxis().isVertical() && alongX) {
            return super.up(state, face).rotateY();
        }
        if (face.getAxis() == axis || face.getAxis().isVertical()) {
            return super.up(state, face);
        }
        return EnumFacing.getFacingFromAxis(alongX
            ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE, axis);
    }

    @Override
    protected EnumFacing right(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(LayeredBlock.AXIS);
        if (axis == EnumFacing.Axis.Y) {
            return super.right(state, face);
        }
        if (face.getAxis().isVertical() && axis == EnumFacing.Axis.X) {
            return super.right(state, face).rotateY();
        }
        if (face.getAxis() == axis || face.getAxis().isVertical()) {
            return super.right(state, face);
        }
        return EnumFacing.getFacingFromAxis(face.getAxisDirection(), EnumFacing.Axis.Y);
    }
}

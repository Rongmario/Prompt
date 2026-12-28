/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.backport.shape.BooleanOp;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/**
 * Create's belt shapes. Each is drawn facing south, then turned. An end block takes one half from
 * the run's shape and the other from the rounded end.
 */
public final class BeltShapes {

    private static final VoxelShape SLOPE_DOWN = slopePart(false);

    private static final VoxelShape SLOPE_UP = slopePart(true);

    private static final VoxelShape FLAT_FULL = Shapes.boxPixels(1, 3, 0, 15, 13, 16);

    private static final VoxelShape FLAT_END = Shapes.or(
        Shapes.boxPixels(1, 4, 0, 15, 12, 16), Shapes.boxPixels(1, 3, 1, 15, 13, 15));

    private static final VoxelShape SIDE_FULL = Shapes.boxPixels(3, 1, 0, 13, 15, 16);

    private static final VoxelShape SIDE_END = Shapes.or(
        Shapes.boxPixels(4, 1, 0, 12, 15, 16), Shapes.boxPixels(3, 1, 1, 13, 15, 15));

    private static final VoxelShape SOUTH_HALF = Shapes.boxPixels(0, -5, 8, 16, 21, 16);

    private static final VoxelShape NORTH_HALF = Shapes.boxPixels(0, -5, 0, 16, 21, 8);

    private static final VoxelShape BELOW_RIDERS = Shapes.boxPixels(0, 0, 0, 16, 19, 16);

    private static final Map<IBlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private static final Map<IBlockState, VoxelShape> CUT_SHAPES = new ConcurrentHashMap<>();

    private BeltShapes() {}

    public static VoxelShape get(IBlockState state) {
        return SHAPES.computeIfAbsent(state, BeltShapes::create);
    }

    /** What an entity meets before the belt has taken it on, cut off above the surface. */
    public static VoxelShape getForNewcomers(IBlockState state) {
        return CUT_SHAPES.computeIfAbsent(state,
            key -> Shapes.join(BELOW_RIDERS, get(key), BooleanOp.AND));
    }

    /** What a casing fills under a belt. Upright and sideways belts have none to speak of. */
    public static VoxelShape casing(IBlockState state) {
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        BeltPart part = state.getValue(BeltBlock.PART);
        BeltSlope slope = BeltBlock.getSlope(state);
        VoxelShape full = Shapes.boxPixels(0, 0, 0, 16, 11, 16);
        if (slope == BeltSlope.VERTICAL || slope == BeltSlope.SIDEWAYS) {
            return Shapes.empty();
        }
        boolean upward = slope == BeltSlope.UPWARD;
        if (slope == BeltSlope.HORIZONTAL || part == BeltPart.START && upward
            || part == BeltPart.END && !upward) {
            return full;
        }
        boolean forward = part == BeltPart.END || part != BeltPart.START && upward;
        return Shapes.forHorizontal(Shapes.boxPixels(0, 0, 5, 16, 11, 16)).get(forward ? facing : facing.getOpposite());
    }

    private static VoxelShape create(IBlockState state) {
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        BeltPart part = state.getValue(BeltBlock.PART);
        BeltSlope slope = BeltBlock.getSlope(state);
        boolean end = part == BeltPart.START || part == BeltPart.END;

        VoxelShape full = switch (slope) {
            case HORIZONTAL, VERTICAL -> FLAT_FULL;
            case SIDEWAYS -> SIDE_FULL;
            case UPWARD -> SLOPE_UP;
            case DOWNWARD -> SLOPE_DOWN;
        };
        VoxelShape rounded = slope == BeltSlope.SIDEWAYS ? SIDE_END : FLAT_END;
        VoxelShape south = !end ? full
            : part == BeltPart.END ? halves(rounded, full) : halves(full, rounded);

        if (slope != BeltSlope.VERTICAL) {
            // A run's middle looks the same from either end, but a slope does not.
            EnumFacing turned = end || slope.isDiagonal() ? facing
                : facing.getAxis() == EnumFacing.Axis.Z ? EnumFacing.SOUTH : EnumFacing.EAST;
            return Shapes.forHorizontal(south).get(turned);
        }

        EnumFacing turned = end ? facing
            : facing.getAxis() == EnumFacing.Axis.Z ? EnumFacing.SOUTH : EnumFacing.EAST;
        VoxelShape upright = Shapes.rotate(south, EnumFacing.Axis.X, 3);
        if (turned.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE) {
            upright = Shapes.rotate(upright, EnumFacing.Axis.X, 2);
        }
        return Shapes.rotate(upright, EnumFacing.Axis.Y, turned.getHorizontalIndex());
    }

    private static VoxelShape halves(VoxelShape southPart, VoxelShape northPart) {
        return Shapes.or(Shapes.join(SOUTH_HALF, southPart, BooleanOp.AND),
            Shapes.join(NORTH_HALF, northPart, BooleanOp.AND));
    }

    /** A stair of sixteen slices, one pixel to each. */
    private static VoxelShape slopePart(boolean ascending) {
        VoxelShape slice = Shapes.boxPixels(1, 0, 15, 15, 11, 16);
        VoxelShape result = Shapes.empty();
        for (int i = 0; i < 16; i++) {
            result = Shapes.or(result,
                slice.move(0, (ascending ? 10 - i : i - 5) / 16.0D, -i / 16.0D));
        }
        return result;
    }
}

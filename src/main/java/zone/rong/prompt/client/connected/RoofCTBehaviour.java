/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;

/** The tops of copper roofing run on into ridges, gutters and hips. */
@SideOnly(Side.CLIENT)
public class RoofCTBehaviour extends CTBehaviour {

    private final CTShift flat;
    private final CTShift stair;
    private final Set<Block> roofing;

    public RoofCTBehaviour(CTShift flat, CTShift stair, Set<Block> roofing) {
        this.flat = flat;
        this.stair = stair;
        this.roofing = roofing;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        if (face != EnumFacing.UP) {
            return null;
        }
        return isUprightStair(state) ? this.stair : this.flat;
    }

    private static boolean isUprightStair(IBlockState state) {
        return state.getBlock() instanceof BlockStairs
            && state.getValue(BlockStairs.HALF) == BlockStairs.EnumHalf.BOTTOM;
    }

    /** A stair shows the tile for its own shape, whatever is around it. */
    @Override
    public int joined(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        if (!isUprightStair(state)) {
            return super.joined(world, pos, state, face);
        }
        BlockStairs.EnumShape shape = state.getValue(BlockStairs.SHAPE);
        EnumFacing facing = state.getValue(BlockStairs.FACING);
        if (shape == BlockStairs.EnumShape.OUTER_LEFT || shape == BlockStairs.EnumShape.INNER_LEFT) {
            facing = facing.rotateYCCW();
        }
        int type = switch (shape) {
            case STRAIGHT -> 0;
            case INNER_LEFT, INNER_RIGHT -> 1;
            case OUTER_LEFT, OUTER_RIGHT -> 2;
        };
        int turn = facing.getHorizontalIndex();
        return (type >= 2 ? CTType.UP : 0) | (type % 2 == 1 ? CTType.RIGHT : 0)
            | (turn >= 2 ? CTType.LEFT : 0) | (turn % 2 == 1 ? CTType.DOWN : 0);
    }

    @Override
    protected boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                                 BlockPos otherPos, EnumFacing face, @Nullable EnumFacing sideways,
                                 @Nullable EnumFacing vertical) {
        if (this.connects(world, pos, state, other)
            || this.connectsHigh(world, pos, state, other, world.getBlockState(otherPos.up()))) {
            return true;
        }
        if (sideways != null && vertical != null) {
            return false;
        }
        EnumFacing step = sideways != null ? sideways : vertical;
        if (step == null || step.getAxis().isVertical()) {
            return false;
        }
        for (EnumFacing turned : new EnumFacing[] { step.rotateY(), step.rotateYCCW() }) {
            BlockPos beside = pos.offset(turned);
            if (this.connectsHigh(world, pos, state, world.getBlockState(beside),
                world.getBlockState(beside.up()))) {
                return true;
            }
        }
        return false;
    }

    /** Level with another piece of roofing. */
    private boolean connects(IBlockAccess world, BlockPos pos, IBlockState state, IBlockState other) {
        double top = top(world, pos, state);
        return top == (this.roofing.contains(other.getBlock()) ? top(world, pos, other) : 0);
    }

    /** Running up into something that stands higher. */
    private boolean connectsHigh(IBlockAccess world, BlockPos pos, IBlockState state, IBlockState other,
                                 IBlockState aboveOther) {
        if (isBottomSlab(state)) {
            if (other.getBlock() instanceof BlockSlab && !isBottomSlab(other)) {
                return true;
            }
            return top(world, pos, other) > top(world, pos, state);
        }
        return top(world, pos, aboveOther) > 0;
    }

    private static boolean isBottomSlab(IBlockState state) {
        return state.getBlock() instanceof BlockSlab slab && !slab.isDouble()
            && state.getValue(BlockSlab.HALF) == BlockSlab.EnumBlockHalf.BOTTOM;
    }

    private static double top(IBlockAccess world, BlockPos pos, IBlockState state) {
        AxisAlignedBB box = state.getCollisionBoundingBox(world, pos);
        return box == null ? Double.NEGATIVE_INFINITY : box.maxY;
    }
}

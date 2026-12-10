/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.gauge;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;

/**
 * A gauge. It sits against the block it is placed on and takes a shaft through its own axis.
 */
public abstract class GaugeBlock extends DirectionalAxisKineticBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 2 / 16.0D, 1);

    protected GaugeBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        double depth = 2 / 16.0D;
        switch (facing) {
            case DOWN: return new AxisAlignedBB(0, 1 - depth, 0, 1, 1, 1);
            case UP: return SHAPE;
            case NORTH: return new AxisAlignedBB(0, 0, 1 - depth, 1, 1, 1);
            case SOUTH: return new AxisAlignedBB(0, 0, 0, 1, 1, depth);
            case WEST: return new AxisAlignedBB(1 - depth, 0, 0, 1, 1, 1);
            default: return new AxisAlignedBB(0, 0, 0, depth, 1, 1);
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** The dial faces away from the block it is mounted on, so the shaft runs across it. */
    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        boolean alongFirst = state.getValue(AXIS_ALONG_FIRST_COORDINATE);
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            return alongFirst ? EnumFacing.Axis.X : EnumFacing.Axis.Z;
        }
        if (alongFirst) {
            return EnumFacing.Axis.Y;
        }
        return facing.getAxis() == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    public static class Speed extends GaugeBlock {

        public Speed(BlockProperties properties) {
            super(properties);
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new SpeedGaugeBlockEntity();
        }
    }

    public static class Stress extends GaugeBlock {

        public Stress(BlockProperties properties) {
            super(properties);
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new StressGaugeBlockEntity();
        }
    }
}

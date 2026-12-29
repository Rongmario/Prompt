/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.copycat;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A copycat step. It is a quarter block along one wall, at the floor or at the ceiling.
 */
public class CopycatStepBlock extends CopycatBlock {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool TOP = PropertyBool.create("top");

    private static final double HEIGHT = 8 / 16.0D;

    private static final double DEPTH = 8 / 16.0D;

    public CopycatStepBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(TOP, false));
    }

    @Override
    protected boolean ignoresConnectivity(IBlockAccess world, IBlockState state, EnumFacing face,
                                          BlockPos from, BlockPos to) {
        IBlockState other = world.getBlockState(to);
        if (other.getBlock() != this) {
            return true;
        }
        BlockPos step = from.subtract(to);
        if (!state.getValue(TOP).equals(other.getValue(TOP))) {
            return step.getY() == 0;
        }
        EnumFacing facing = state.getValue(FACING);
        return facing == other.getValue(FACING).getOpposite()
            && step.getX() * facing.getXOffset() + step.getZ() * facing.getZOffset() >= 0;
    }

    @Override
    public boolean connectsTexturesToward(IBlockAccess world, BlockPos from, BlockPos to, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        IBlockState other = world.getBlockState(to);
        if (from.equals(to.offset(facing)) || other.getBlock() != this) {
            return false;
        }
        BlockPos step = from.subtract(to);
        boolean sameHalf = state.getValue(TOP).equals(other.getValue(TOP));
        if (step.getY() != 0) {
            return !sameHalf && step.getY() > 0 == other.getValue(TOP);
        }
        return sameHalf && other.getValue(FACING) == facing.getOpposite()
            || other == state && step.getX() * facing.getXOffset() + step.getZ() * facing.getZOffset() == 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return this.extendedState(FACING, TOP);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(TOP, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(TOP) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        boolean top = facing == EnumFacing.DOWN
            || facing.getAxis().isHorizontal() && hitY > 0.5F;
        EnumFacing horizontal =
            placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(FACING, horizontal)
            .withProperty(TOP, top);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        double minY = state.getValue(TOP) ? 1 - HEIGHT : 0;
        double maxY = state.getValue(TOP) ? 1 : HEIGHT;
        switch (state.getValue(FACING)) {
            case NORTH: return new AxisAlignedBB(0, minY, 0, 1, maxY, DEPTH);
            case SOUTH: return new AxisAlignedBB(0, minY, 1 - DEPTH, 1, maxY, 1);
            case WEST: return new AxisAlignedBB(0, minY, 0, DEPTH, maxY, 1);
            default: return new AxisAlignedBB(1 - DEPTH, minY, 0, 1, maxY, 1);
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
}

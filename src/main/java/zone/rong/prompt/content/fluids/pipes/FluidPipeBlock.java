/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.pipes;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A fluid pipe. It carries no fluid of its own, it is the pumps on it that move fluid between the
 * tanks at its ends.
 *
 * <p>Create simulates a pressure wave through every pipe segment, each with its own flow and a
 * rendered column of fluid, and lets a wrench block a connection. Prompt treats a run of pipe as a
 * graph a pump walks, so the pipe keeps no state and a connection is made wherever something can
 * take fluid. Six connection flags will not fit in metadata either, so they are computed from the
 * world the way vanilla's panes and fences are. See {@code docs/divergences.md}.
 */
public class FluidPipeBlock extends BaseBlock {

    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    private static final AxisAlignedBB CORE =
        new AxisAlignedBB(4 / 16.0D, 4 / 16.0D, 4 / 16.0D, 12 / 16.0D, 12 / 16.0D, 12 / 16.0D);

    public FluidPipeBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(NORTH, false).withProperty(SOUTH, false)
            .withProperty(EAST, false).withProperty(WEST, false)
            .withProperty(UP, false).withProperty(DOWN, false));
    }

    public static PropertyBool propertyOf(EnumFacing side) {
        switch (side) {
            case NORTH: return NORTH;
            case SOUTH: return SOUTH;
            case EAST: return EAST;
            case WEST: return WEST;
            case UP: return UP;
            default: return DOWN;
        }
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            state = state.withProperty(propertyOf(side), canConnectTo(world, pos, side));
        }
        return state;
    }

    /** A pipe reaches for any neighbour that can take or give fluid. */
    public static boolean canConnectTo(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos neighbourPos = pos.offset(side);
        IBlockState neighbour = world.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof FluidPipeBlock
            || neighbour.getBlock() instanceof GlassFluidPipeBlock
            || neighbour.getBlock() instanceof zone.rong.prompt.content.fluids.pump.PumpBlock) {
            return true;
        }
        net.minecraft.tileentity.TileEntity blockEntity = world.getTileEntity(neighbourPos);
        return blockEntity != null && blockEntity.hasCapability(
            CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return CORE;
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

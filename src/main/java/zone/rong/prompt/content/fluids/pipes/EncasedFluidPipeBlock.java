/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A pipe inside a casing. It is a full block, so its connections only decide which faces show a
 * pipe end.
 */
public class EncasedFluidPipeBlock extends BaseBlock {

    public static final PropertyBool NORTH = FluidPipeBlock.NORTH;
    public static final PropertyBool SOUTH = FluidPipeBlock.SOUTH;
    public static final PropertyBool EAST = FluidPipeBlock.EAST;
    public static final PropertyBool WEST = FluidPipeBlock.WEST;
    public static final PropertyBool UP = FluidPipeBlock.UP;
    public static final PropertyBool DOWN = FluidPipeBlock.DOWN;

    public EncasedFluidPipeBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(NORTH, false).withProperty(SOUTH, false)
            .withProperty(EAST, false).withProperty(WEST, false)
            .withProperty(UP, false).withProperty(DOWN, false));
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
            state = state.withProperty(FluidPipeBlock.propertyOf(side),
                FluidPipeBlock.canConnectTo(world, pos, side));
        }
        return state;
    }
}

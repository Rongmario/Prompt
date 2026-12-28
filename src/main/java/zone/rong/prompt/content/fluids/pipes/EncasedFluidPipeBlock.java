/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.RayTraceResult;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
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
public class EncasedFluidPipeBlock extends BaseBlock implements IWrenchable {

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
        return Surroundings.container(this, NORTH, SOUTH, EAST, WEST, UP, DOWN);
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FluidPipeBlockEntity();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        FluidPipeBlock.updateOpenSides(world, pos, null, null);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        EnumFacing side = EnumFacing.getFacingFromVector(fromPos.getX() - pos.getX(),
            fromPos.getY() - pos.getY(), fromPos.getZ() - pos.getZ());
        FluidPipeBlock.updateOpenSides(world, pos, side.getOpposite(), side);
        super.neighborChanged(state, world, pos, block, fromPos);
    }

    /** Takes the casing off. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (!world.isRemote) {
            int open = FluidPipeBlock.openSides(world, pos);
            EnumFacing first = open == 0 ? EnumFacing.UP
                : EnumFacing.byIndex(Integer.numberOfTrailingZeros(open));
            world.playEvent(2001, pos, Block.getStateId(state));
            FluidPipeBlock.toPlain(world, pos, open, first);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return AllBlocks.FLUID_PIPE.asStack();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FluidPipeBlock.withOpenSides(state, FluidPipeBlock.openSides(world, pos));
    }
}

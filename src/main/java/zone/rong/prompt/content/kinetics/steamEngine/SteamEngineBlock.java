/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;

/**
 * A steam engine. It is placed against a fluid tank and faces the shaft it drives, which stands two
 * blocks out. The shaft is a powered one for as long as the engine is there.
 */
public class SteamEngineBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockDirectional.FACING;

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(1, 0, 1, 15, 15, 15));

    public SteamEngineBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    /** The tank that was clicked, or any other tank the engine can stand on. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing attached = canAttach(world, pos, facing) ? facing : Arrays.stream(EnumFacing.VALUES)
            .filter(side -> canAttach(world, pos, side)).findFirst().orElse(facing);
        return this.getDefaultState().withProperty(FACING, attached);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos)
            && Arrays.stream(EnumFacing.VALUES).anyMatch(side -> canAttach(world, pos, side));
    }

    private static boolean canAttach(World world, BlockPos pos, EnumFacing facing) {
        return world.getBlockState(pos.offset(facing.getOpposite()))
            .getBlock() instanceof FluidTankBlock;
    }

    public static BlockPos getShaftPos(IBlockState state, BlockPos pos) {
        return pos.offset(state.getValue(FACING), 2);
    }

    /** A shaft that points at the engine has nothing for the engine to push round. */
    public static boolean isShaftValid(IBlockState state, IBlockState shaft) {
        return (AllBlocks.SHAFT.has(shaft) || AllBlocks.POWERED_SHAFT.has(shaft))
            && shaft.getValue(ShaftBlock.AXIS) != state.getValue(FACING).getAxis();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        updateBoiler(world, pos.offset(state.getValue(FACING).getOpposite()));
        BlockPos shaftPos = getShaftPos(state, pos);
        IBlockState shaft = world.getBlockState(shaftPos);
        if (isShaftValid(state, shaft)) {
            world.setBlockState(shaftPos, PoweredShaftBlock.getEquivalent(shaft));
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        updateBoiler(world, pos.offset(state.getValue(FACING).getOpposite()));
        BlockPos shaftPos = getShaftPos(state, pos);
        if (world.getTileEntity(shaftPos) instanceof PoweredShaftBlockEntity shaft) {
            shaft.remove(pos);
            world.scheduleUpdate(shaftPos, AllBlocks.POWERED_SHAFT.get(), 1);
        }
    }

    private static void updateBoiler(World world, BlockPos tankPos) {
        if (!world.isRemote && world.getTileEntity(tankPos) instanceof FluidTankBlockEntity tank) {
            tank.updateBoilerState();
        }
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SteamEngineBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING)).bounds();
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

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.steamEngine;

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
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A steam engine. It is placed against a fluid tank and faces the shaft it drives.
 */
public class SteamEngineBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockDirectional.FACING;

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

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing);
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
        EnumFacing facing = state.getValue(FACING);
        double depth = 12 / 16.0D;
        switch (facing) {
            case UP: return new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, depth,
                14 / 16.0D);
            case DOWN: return new AxisAlignedBB(2 / 16.0D, 1 - depth, 2 / 16.0D, 14 / 16.0D, 1,
                14 / 16.0D);
            case NORTH: return new AxisAlignedBB(2 / 16.0D, 2 / 16.0D, 0, 14 / 16.0D, 14 / 16.0D,
                depth);
            case SOUTH: return new AxisAlignedBB(2 / 16.0D, 2 / 16.0D, 1 - depth, 14 / 16.0D,
                14 / 16.0D, 1);
            case WEST: return new AxisAlignedBB(0, 2 / 16.0D, 2 / 16.0D, depth, 14 / 16.0D,
                14 / 16.0D);
            default: return new AxisAlignedBB(1 - depth, 2 / 16.0D, 2 / 16.0D, 1, 14 / 16.0D,
                14 / 16.0D);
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

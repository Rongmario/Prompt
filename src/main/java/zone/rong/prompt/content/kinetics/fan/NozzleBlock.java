/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.fan;

import net.minecraft.block.Block;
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
 * The nozzle. It only survives on the face a fan blows out of, and breaks when that fan goes.
 */
public class NozzleBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockDirectional.FACING;

    public NozzleBlock(BlockProperties properties) {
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new NozzleBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        double low = 2 / 16.0D;
        double high = 14 / 16.0D;
        switch (state.getValue(FACING)) {
            case DOWN: return new AxisAlignedBB(low, 10 / 16.0D, low, high, 1, high);
            case UP: return new AxisAlignedBB(low, 0, low, high, 6 / 16.0D, high);
            case NORTH: return new AxisAlignedBB(low, low, 10 / 16.0D, high, high, 1);
            case SOUTH: return new AxisAlignedBB(low, low, 0, high, high, 6 / 16.0D);
            case WEST: return new AxisAlignedBB(10 / 16.0D, low, low, 1, high, high);
            default: return new AxisAlignedBB(0, low, low, 6 / 16.0D, high, high);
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

    /** The fan it sits on is what holds it up. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote || !fromPos.equals(pos.offset(state.getValue(FACING).getOpposite()))) {
            return;
        }
        if (!canStay(world, pos, state)) {
            world.destroyBlock(pos, true);
        }
    }

    private static boolean canStay(World world, BlockPos pos, IBlockState state) {
        EnumFacing towardsFan = state.getValue(FACING).getOpposite();
        TileEntity blockEntity = world.getTileEntity(pos.offset(towardsFan));
        return blockEntity instanceof EncasedFanBlockEntity fan
            && fan.getAirflowOriginSide() == towardsFan.getOpposite();
    }
}

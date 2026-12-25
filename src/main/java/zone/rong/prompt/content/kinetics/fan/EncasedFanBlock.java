/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.fan;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.chute.AbstractChuteBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * A full block, so it needs no shape of its own. The shaft enters the back and the air leaves the
 * front.
 */
public class EncasedFanBlock extends DirectionalKineticBlock {

    public EncasedFanBlock(BlockProperties properties) {
        super(properties);
    }

    /**
     * Points away from the face that was clicked, or into the player when they sneak, matching
     * Create. A neighbouring shaft wins over both.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        // Onto or under a chute, the fan turns to blow into it.
        if (AbstractChuteBlock.isChute(world.getBlockState(pos.offset(facing.getOpposite())))) {
            return this.getDefaultState().withProperty(FACING, facing.getOpposite());
        }
        if (AbstractChuteBlock.isChute(world.getBlockState(pos.offset(facing)))) {
            return this.getDefaultState().withProperty(FACING, facing);
        }
        EnumFacing preferred = getPreferredFacing(world, pos);
        if (preferred == null) {
            preferred = facing.getOpposite();
        }
        boolean sneaking = placer != null && placer.isSneaking();
        return this.getDefaultState().withProperty(FACING, sneaking ? preferred : preferred.getOpposite());
    }

    private static @Nullable EnumFacing getPreferredFacing(World world, BlockPos pos) {
        EnumFacing preferred = null;
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos neighbour = pos.offset(side);
            IBlockState state = world.getBlockState(neighbour);
            if (!(state.getBlock() instanceof IRotate rotate)) {
                continue;
            }
            if (!rotate.hasShaftTowards(world, neighbour, state, side.getOpposite())) {
                continue;
            }
            if (preferred != null && preferred.getAxis() != side.getAxis()) {
                return null;
            }
            preferred = side;
        }
        return preferred;
    }

    /**
     * A block appearing or going in the column changes how far the air reaches.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.getTileEntity(pos) instanceof EncasedFanBlockEntity fan) {
            fan.blockInFrontChanged();
        }
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new EncasedFanBlockEntity();
    }
}

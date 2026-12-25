/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/**
 * The elevator's own pulley. It carries its platform to whichever floor was called rather than
 * paying out rope while it is told to, so there is no movement mode to cycle and clicking it only
 * starts and stops.
 */
public class ElevatorPulleyBlock extends HorizontalKineticBlock {

    public ElevatorPulleyBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(
            this.blockState.getBaseState().withProperty(HORIZONTAL_FACING, EnumFacing.NORTH));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing preferred = getPreferredHorizontalFacing(world, pos);
        if (preferred != null) {
            return this.getDefaultState()
                .withProperty(HORIZONTAL_FACING, preferred.rotateY());
        }
        return this.getDefaultState().withProperty(HORIZONTAL_FACING,
            placer == null ? facing.getOpposite() : placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (player.isSneaking() || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote
            && world.getTileEntity(pos) instanceof ElevatorPulleyBlockEntity pulley) {
            pulley.clicked();
        }
        return true;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).rotateY().getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return this.getRotationAxis(state) == face.getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ElevatorPulleyBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex();
    }
}

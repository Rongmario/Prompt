/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.waterwheel;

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
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * A wheel driven by the water flowing past the four blocks around its rim.
 */
public class WaterWheelBlock extends DirectionalKineticBlock {

    public WaterWheelBlock(BlockProperties properties) {
        super(properties);
    }

    public static boolean isWaterWheel(IBlockState state) {
        return state.getBlock() instanceof WaterWheelBlock;
    }

    /**
     * Two wheels may only touch along their shared axis, so a row of them drives one shaft rather
     * than overlapping rims.
     */
    private static boolean isValidHere(World world, BlockPos pos, IBlockState state) {
        EnumFacing.Axis axis = state.getValue(FACING).getAxis();
        for (EnumFacing direction : EnumFacing.values()) {
            IBlockState neighbour = world.getBlockState(pos.offset(direction));
            if (!isWaterWheel(neighbour)) {
                continue;
            }
            if (neighbour.getValue(FACING).getAxis() != axis || axis != direction.getAxis()) {
                return false;
            }
        }
        return true;
    }

    /**
     * A wheel only cares about its axis, so placement collapses the two directions of an axis onto
     * the positive one. Otherwise two wheels on the same shaft could disagree about their facing
     * and refuse to sit next to each other.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        return world.getTileEntity(pos) instanceof WaterWheelBlockEntity wheel
            && wheel.applyMaterialIfValid(player.getHeldItem(hand));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing preferred = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta,
            placer, hand).getValue(FACING);
        return this.getDefaultState().withProperty(FACING,
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, preferred.getAxis()));
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote && !isValidHere(world, pos, state)) {
            world.destroyBlock(pos, true);
            return;
        }
        this.scheduleFlowCheck(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, net.minecraft.block.Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (!world.isRemote && !isValidHere(world, pos, state)) {
            world.destroyBlock(pos, true);
            return;
        }
        this.scheduleFlowCheck(world, pos, state);
    }

    /**
     * Water settles over several ticks after a change, so the score is read on a scheduled tick
     * rather than straight away.
     */
    private void scheduleFlowCheck(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote || world.isUpdateScheduled(pos, this)) {
            return;
        }
        world.scheduleUpdate(pos, this, 1);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random random) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof WaterWheelBlockEntity wheel) {
            wheel.determineAndApplyFlowScore();
        }
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return state.getValue(FACING).getAxis() == face.getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new WaterWheelBlockEntity();
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 1.0F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 1.125F;
    }

    /**
     * Liquid on top of a wheel may not leave along its axle, so that it runs down the wheel.
     */
    public static boolean blocksSpill(IBlockAccess world, BlockPos from, BlockPos to) {
        if (to.getY() != from.getY()) {
            return false;
        }
        BlockPos pos = from.down();
        IBlockState below = world.getBlockState(pos);
        if (below.getBlock() instanceof WaterWheelStructuralBlock structure) {
            if (structure.stillValid(world, pos, below, false)) {
                below = world.getBlockState(WaterWheelStructuralBlock.getMaster(world, pos, below));
            }
        } else if (!(below.getBlock() instanceof WaterWheelBlock)) {
            return false;
        }
        EnumFacing.Axis flow = from.getX() == to.getX() ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
        return below.getBlock() instanceof IRotate wheel && wheel.getRotationAxis(below) == flow;
    }
}

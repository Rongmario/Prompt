/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.diodes;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * What Create's diodes share with a vanilla repeater. The output leaves through the face the
 * block points at, and the input is read from the face behind it.
 *
 * <p>Create keeps the diode's own input in a POWERED block state. Four facings, inverted, powered
 * and powering is 32 metadata values, so the input is read from the world instead and the
 * powered-input models are unused. See {@code docs/divergences.md}.
 */
public abstract class AbstractDiodeBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 2 / 16.0, 1);

    protected AbstractDiodeBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).isTopSolid() && super.canPlaceBlockAt(world, pos);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING,
            placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(FACING) == side ? this.getOutputSignal(world, pos, state) : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos,
                              EnumFacing side) {
        return this.getWeakPower(state, world, pos, side);
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != null && side.getAxis() == state.getValue(FACING).getAxis();
    }

    protected abstract int getOutputSignal(IBlockAccess world, BlockPos pos, IBlockState state);

    /** Whether the face behind the diode is being powered. */
    public static boolean isPoweredAtBack(World world, BlockPos pos, IBlockState state) {
        EnumFacing back = state.getValue(FACING).getOpposite();
        BlockPos source = pos.offset(back);
        return world.getRedstonePower(source, back) > 0;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos,
                state.withProperty(FACING, state.getValue(FACING).rotateY()), 3);
        }
        return EnumActionResult.SUCCESS;
    }
}

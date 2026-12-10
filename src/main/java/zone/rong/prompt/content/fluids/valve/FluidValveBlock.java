/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.valve;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A valve in a pipe. Fluid passes only while it is open.
 *
 * <p>Create also stores which way across the pipe its handle lies, which with its facing and its
 * state is twenty-four blockstates. Prompt keeps the facing and the state. See
 * {@code docs/divergences.md}.
 */
public class FluidValveBlock extends DirectionalKineticBlock implements IWrenchable {

    public static final PropertyBool ENABLED = PropertyBool.create("enabled");

    private static final AxisAlignedBB SHAPE_X =
        new AxisAlignedBB(0, 2 / 16.0D, 2 / 16.0D, 1, 14 / 16.0D, 14 / 16.0D);

    private static final AxisAlignedBB SHAPE_Y =
        new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, 1, 14 / 16.0D);

    private static final AxisAlignedBB SHAPE_Z =
        new AxisAlignedBB(2 / 16.0D, 2 / 16.0D, 0, 14 / 16.0D, 14 / 16.0D, 1);

    public FluidValveBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(ENABLED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, ENABLED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(ENABLED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(ENABLED) ? 8 : 0);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    /** The handle turns across the pipe, so a shaft meets it at the pipe's ends. */
    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FluidValveBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(FACING).getAxis()) {
            case X: return SHAPE_X;
            case Y: return SHAPE_Y;
            default: return SHAPE_Z;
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

    /** A wrench opens and shuts the valve by hand. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos,
                state.withProperty(ENABLED, !state.getValue(ENABLED)));
        }
        return EnumActionResult.SUCCESS;
    }

    public static boolean isOpen(IBlockState state) {
        return state.getBlock() instanceof FluidValveBlock && state.getValue(ENABLED);
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * The mechanical arm. It sits on the floor or hangs from a ceiling, and its cog turns underneath.
 */
public class ArmBlock extends KineticBlock implements IRotate {

    public static final PropertyBool CEILING = PropertyBool.create("ceiling");

    private static final AxisAlignedBB FLOOR_SHAPE =
        new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, 10 / 16.0D, 14 / 16.0D);

    private static final AxisAlignedBB CEILING_SHAPE =
        new AxisAlignedBB(2 / 16.0D, 6 / 16.0D, 2 / 16.0D, 14 / 16.0D, 1, 14 / 16.0D);

    public ArmBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(CEILING, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, CEILING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(CEILING, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(CEILING) ? 1 : 0;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face == (state.getValue(CEILING) ? EnumFacing.UP : EnumFacing.DOWN);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(CEILING) ? CEILING_SHAPE : FLOOR_SHAPE;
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ArmBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(CEILING, facing == EnumFacing.DOWN);
    }

    /** Clicking the arm starts and ends marking the blocks it works with. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ArmBlockEntity arm) || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            arm.toggleSelection(player);
        }
        return true;
    }
}

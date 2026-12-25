/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import javax.annotation.Nullable;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A kinetic block whose axis is always horizontal, so its state holds X or Z and nothing else.
 */
public abstract class HorizontalAxisKineticBlock extends KineticBlock {

    public static final PropertyEnum<EnumFacing.Axis> HORIZONTAL_AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z);

    protected HorizontalAxisKineticBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_AXIS, EnumFacing.Axis.Z));
    }

    /**
     * The axis of a neighbouring shaft, so a controller dropped into a line picks the line up.
     * Null when two neighbours disagree.
     */
    public static @Nullable EnumFacing.Axis getPreferredHorizontalAxis(World world, BlockPos pos) {
        EnumFacing preferred = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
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
        return preferred == null ? null : preferred.getAxis();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing.Axis preferred = getPreferredHorizontalAxis(world, pos);
        if (preferred == null) {
            EnumFacing horizontal = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
            preferred = horizontal.rotateY().getAxis();
        }
        return this.getDefaultState().withProperty(HORIZONTAL_AXIS, preferred);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        EnumFacing.Axis axis = state.getValue(HORIZONTAL_AXIS);
        EnumFacing turned = rotation.rotate(EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis));
        return state.withProperty(HORIZONTAL_AXIS, turned.getAxis());
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(HORIZONTAL_AXIS,
            (meta & 1) == 0 ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_AXIS) == EnumFacing.Axis.X ? 1 : 0;
    }
}

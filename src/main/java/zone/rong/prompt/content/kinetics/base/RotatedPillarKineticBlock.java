/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A kinetic block that turns about one of the three axes.
 */
public abstract class RotatedPillarKineticBlock extends KineticBlock {

    public static final PropertyEnum<EnumFacing.Axis> AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class);

    protected RotatedPillarKineticBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Y));
    }

    /**
     * The axis a neighbour's shaft already points along, so a placed component lines up with what
     * it is being attached to. Null when the neighbours disagree or none offers a shaft.
     */
    public static EnumFacing.Axis getPreferredAxis(World world, BlockPos pos) {
        EnumFacing.Axis preferred = null;
        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            BlockPos neighbourPos = pos.offset(side);
            IBlockState neighbourState = world.getBlockState(neighbourPos);
            if (!(neighbourState.getBlock() instanceof IRotate rotate)) {
                continue;
            }
            if (!rotate.hasShaftTowards(world, neighbourPos, neighbourState, side.getOpposite())) {
                continue;
            }
            if (preferred != null && preferred != side.getAxis()) {
                return null;
            }
            preferred = side.getAxis();
        }
        return preferred;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AXIS, AxisHelper.AXES[meta % AxisHelper.AXES.length]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal();
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        if (rotation != Rotation.CLOCKWISE_90 && rotation != Rotation.COUNTERCLOCKWISE_90) {
            return state;
        }
        return switch (state.getValue(AXIS)) {
            case X -> state.withProperty(AXIS, EnumFacing.Axis.Z);
            case Z -> state.withProperty(AXIS, EnumFacing.Axis.X);
            case Y -> state;
        };
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing.Axis preferred = getPreferredAxis(world, pos);
        if (preferred != null && (placer == null || !placer.isSneaking())) {
            return this.getDefaultState().withProperty(AXIS, preferred);
        }
        return this.getDefaultState().withProperty(AXIS, facing.getAxis());
    }
}

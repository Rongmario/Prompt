/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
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
 * A block that points one way and spins around one of the two axes perpendicular to that.
 *
 * <p>The saw and the drill face a direction, but their shaft can enter from either side, so the
 * facing alone does not say which way they turn. {@link #AXIS_ALONG_FIRST_COORDINATE} picks between
 * the two, named for the first of the coordinates the facing axis leaves free.
 */
public abstract class DirectionalAxisKineticBlock extends DirectionalKineticBlock {

    public static final PropertyBool AXIS_ALONG_FIRST_COORDINATE = PropertyBool.create("axis_along_first");

    protected DirectionalAxisKineticBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, false));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState()
            .withProperty(FACING, facing)
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, this.alongFirstFor(world, pos, facing, placer));
    }

    /**
     * A neighbouring shaft decides the alignment where there is one. Otherwise the placer's own
     * facing does, so a saw dropped on the floor cuts across the direction they are looking.
     */
    private boolean alongFirstFor(World world, BlockPos pos, EnumFacing facing,
                                  EntityLivingBase placer) {
        EnumFacing.Axis faceAxis = facing.getAxis();

        if (faceAxis.isHorizontal()) {
            EnumFacing perpendicular = faceAxis == EnumFacing.Axis.X ? EnumFacing.SOUTH : EnumFacing.EAST;
            if (prefersConnectionTo(world, pos, EnumFacing.UP)
                || prefersConnectionTo(world, pos, EnumFacing.DOWN)
                || prefersConnectionTo(world, pos, perpendicular)
                || prefersConnectionTo(world, pos, perpendicular.getOpposite())) {
                return faceAxis == EnumFacing.Axis.X;
            }
            return faceAxis == EnumFacing.Axis.Z;
        }

        EnumFacing preferred = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (!prefersConnectionTo(world, pos, side)) {
                continue;
            }
            if (preferred != null && preferred.getAxis() != side.getAxis()) {
                preferred = null;
                break;
            }
            preferred = side;
        }
        if (preferred != null) {
            return preferred.getAxis() == EnumFacing.Axis.X;
        }

        return placer != null && this.isAlongFirstWhenFacing(placer.getHorizontalFacing());
    }

    /** Which way a block on a floor or ceiling is aligned when no shaft decides it. */
    protected boolean isAlongFirstWhenFacing(EnumFacing look) {
        return look.getAxis() == EnumFacing.Axis.X;
    }

    private static boolean prefersConnectionTo(IBlockAccess world, BlockPos pos, EnumFacing facing) {
        BlockPos neighbour = pos.offset(facing);
        IBlockState state = world.getBlockState(neighbour);
        Block block = state.getBlock();
        return block instanceof IRotate rotate
            && rotate.hasShaftTowards(world, neighbour, state, facing.getOpposite());
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        boolean alongFirst = state.getValue(AXIS_ALONG_FIRST_COORDINATE);
        return switch (state.getValue(FACING).getAxis()) {
            case X -> alongFirst ? EnumFacing.Axis.Y : EnumFacing.Axis.Z;
            case Y -> alongFirst ? EnumFacing.Axis.X : EnumFacing.Axis.Z;
            case Z -> alongFirst ? EnumFacing.Axis.X : EnumFacing.Axis.Y;
        };
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        IBlockState rotated = super.withRotation(state, rotation);
        if (rotation.ordinal() % 2 == 1) {
            return rotated.cycleProperty(AXIS_ALONG_FIRST_COORDINATE);
        }
        return rotated;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, AXIS_ALONG_FIRST_COORDINATE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex()
            | (state.getValue(AXIS_ALONG_FIRST_COORDINATE) ? 8 : 0);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.valve;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * A valve in a pipe. Fluid passes only while it is open.
 *
 * <p>The facing, the shaft and the pipe take one axis each. The dial is on both ends of the facing,
 * so metadata leaves out which of the two it is, and the open state fits.
 */
public class FluidValveBlock extends DirectionalAxisKineticBlock {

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
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, false)
            .withProperty(ENABLED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, FACING, AXIS_ALONG_FIRST_COORDINATE, ENABLED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, facing(EnumFacing.Axis.values()[Math.min(2, meta & 3)]))
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, (meta & 4) != 0)
            .withProperty(ENABLED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getAxis().ordinal()
            | (state.getValue(AXIS_ALONG_FIRST_COORDINATE) ? 4 : 0)
            | (state.getValue(ENABLED) ? 8 : 0);
    }

    private static EnumFacing facing(EnumFacing.Axis axis) {
        return EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
    }

    /** The dial faces the placer, and the pipe and the shaft turn to meet what is already there. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        Vec3d look = placer.getLookVec();
        EnumFacing.Axis dial = EnumFacing.getFacingFromVector((float) look.x, (float) look.y,
            (float) look.z).getAxis();
        IBlockState along = this.getDefaultState().withProperty(FACING, facing(dial))
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, true);
        IBlockState across = along.withProperty(AXIS_ALONG_FIRST_COORDINATE, false);
        boolean alongFits = this.meetsNeighbour(world, pos, along);
        boolean acrossFits = this.meetsNeighbour(world, pos, across);
        return switch (dial) {
            case X -> alongFits ? along : across;
            case Y -> (alongFits == acrossFits
                ? placer.getHorizontalFacing().getAxis() == EnumFacing.Axis.X : alongFits)
                ? along : across;
            case Z -> acrossFits ? across : along;
        };
    }

    private boolean meetsNeighbour(World world, BlockPos pos, IBlockState state) {
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos next = pos.offset(side);
            IBlockState neighbour = world.getBlockState(next);
            if (side.getAxis() == getPipeAxis(state) && FluidPipeBlock.canConnectTo(world, pos, side)
                || side.getAxis() == this.getRotationAxis(state)
                && neighbour.getBlock() instanceof IRotate rotate
                && rotate.hasShaftTowards(world, next, neighbour, side.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    /** The one axis that neither the facing nor the shaft is on. */
    public static EnumFacing.Axis getPipeAxis(IBlockState state) {
        EnumFacing.Axis shaft = ((FluidValveBlock) state.getBlock()).getRotationAxis(state);
        return switch (state.getValue(FACING).getAxis()) {
            case X -> shaft == EnumFacing.Axis.Y ? EnumFacing.Axis.Z : EnumFacing.Axis.Y;
            case Y -> shaft == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
            case Z -> shaft == EnumFacing.Axis.X ? EnumFacing.Axis.Y : EnumFacing.Axis.X;
        };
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
        switch (getPipeAxis(state)) {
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

    public static boolean isOpen(IBlockState state) {
        return state.getBlock() instanceof FluidValveBlock && state.getValue(ENABLED);
    }
}

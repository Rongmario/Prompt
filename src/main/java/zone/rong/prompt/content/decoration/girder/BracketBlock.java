/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.GlassFluidPipeBlock;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;

/**
 * A bracket. Fitted to a shaft, cogwheel or pipe it is part of that block, held by its block entity.
 * Set down on its own it decorates whatever it stands against, in the cogwheel's shape.
 */
public class BracketBlock extends DirectionalAxisKineticBlock {

    /** What a fitted bracket wraps. Not in the metadata, which a placed one has no use for. */
    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public enum Type implements IStringSerializable {
        COG, SHAFT, PIPE;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, 4 / 16.0D, 14 / 16.0D);

    public BracketBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState().withProperty(TYPE, Type.COG));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, AXIS_ALONG_FIRST_COORDINATE, TYPE);
    }

    /**
     * The bracket that holds a shaft, cogwheel or pipe from one face. Null where it leaves by that face,
     * or is a pipe that is not straight.
     */
    public @Nullable IBlockState fitting(IBlockAccess world, BlockPos pos, EnumFacing side) {
        IBlockState held = world.getBlockState(pos);
        Block block = held.getBlock();
        EnumFacing.Axis shaft = block instanceof AbstractSimpleShaftBlock
            ? held.getValue(RotatedPillarKineticBlock.AXIS)
            : block instanceof GlassFluidPipeBlock ? held.getValue(GlassFluidPipeBlock.AXIS)
            : block instanceof FluidPipeBlock ? FluidPipeBlock.straightAxis(world, pos) : null;
        if (shaft == null || shaft == side.getAxis()) {
            return null;
        }
        boolean alongFirst = side.getAxis() != EnumFacing.Axis.Z ? shaft == EnumFacing.Axis.Z
            : shaft == EnumFacing.Axis.Y;
        return this.getDefaultState()
            .withProperty(FACING, side)
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, !alongFirst)
            .withProperty(TYPE, block instanceof CogWheelBlock ? Type.COG
                : block instanceof AbstractSimpleShaftBlock ? Type.SHAFT : Type.PIPE);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return false;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return false;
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
}

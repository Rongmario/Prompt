/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import java.util.Locale;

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
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;

/**
 * A bracket. Fitted to a shaft or cogwheel it is part of that block, held by its block entity. Set
 * down on its own it decorates whatever it stands against, in the cogwheel's shape.
 */
public class BracketBlock extends DirectionalAxisKineticBlock {

    /** Which relay a fitted bracket wraps. Not in the metadata, which a placed one has no use for. */
    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public enum Type implements IStringSerializable {
        COG, SHAFT;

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

    /** The bracket that holds a relay from one face, or null where the face is one the shaft leaves by. */
    public @Nullable IBlockState fitting(IBlockState relay, EnumFacing side) {
        EnumFacing.Axis shaft = relay.getValue(RotatedPillarKineticBlock.AXIS);
        if (shaft == side.getAxis()) {
            return null;
        }
        boolean alongFirst = side.getAxis() != EnumFacing.Axis.Z ? shaft == EnumFacing.Axis.Z
            : shaft == EnumFacing.Axis.Y;
        return this.getDefaultState()
            .withProperty(FACING, side)
            .withProperty(AXIS_ALONG_FIRST_COORDINATE, !alongFirst)
            .withProperty(TYPE, relay.getBlock() instanceof CogWheelBlock ? Type.COG : Type.SHAFT);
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

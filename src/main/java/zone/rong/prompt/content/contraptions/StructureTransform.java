/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.PropertyLookup;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * How a captured structure is placed back into the world: an offset, one rotation about one axis,
 * and an optional mirror.
 *
 * <p>Vanilla only rotates a block state about Y. Everything here beyond that is the work of
 * turning a state about X or Z, which is what a bearing on its side or a piston pointing up needs.
 * A block with a direction vanilla cannot handle implements {@link TransformableBlock} instead.
 */
public class StructureTransform {

    /** A structure is never rotated about two axes at once, so one axis is enough. */
    public @Nullable EnumFacing.Axis rotationAxis;

    public BlockPos offset;
    public int angle;
    public Rotation rotation;
    public @Nullable Mirror mirror;

    public StructureTransform(BlockPos offset, int angle, @Nullable EnumFacing.Axis axis,
                              Rotation rotation, @Nullable Mirror mirror) {
        this.offset = offset;
        this.angle = angle;
        this.rotationAxis = axis;
        this.rotation = rotation;
        this.mirror = mirror;
    }

    public StructureTransform(BlockPos offset, @Nullable EnumFacing.Axis axis, Rotation rotation,
                              @Nullable Mirror mirror) {
        this(offset, rotation == Rotation.NONE ? 0 : (4 - rotation.ordinal()) * 90, axis, rotation,
            mirror);
    }

    /**
     * Builds the transform from a rotation in degrees about whichever axis is non-zero, which is
     * how a bearing reports where it has turned to.
     */
    public StructureTransform(BlockPos offset, float xRotation, float yRotation, float zRotation) {
        this.offset = offset;

        if (xRotation != 0) {
            this.rotationAxis = EnumFacing.Axis.X;
            this.angle = Math.round(xRotation / 90) * 90;
        }
        if (yRotation != 0) {
            this.rotationAxis = EnumFacing.Axis.Y;
            this.angle = Math.round(yRotation / 90) * 90;
        }
        if (zRotation != 0) {
            this.rotationAxis = EnumFacing.Axis.Z;
            this.angle = Math.round(zRotation / 90) * 90;
        }

        this.angle %= 360;
        if (this.angle < -90) {
            this.angle += 360;
        }

        this.rotation = switch (this.angle) {
            case -90, 270 -> Rotation.CLOCKWISE_90;
            case 90 -> Rotation.COUNTERCLOCKWISE_90;
            case 180 -> Rotation.CLOCKWISE_180;
            default -> Rotation.NONE;
        };
        this.mirror = Mirror.NONE;
    }

    public Vec3d applyWithoutOffsetUncentered(Vec3d local) {
        Vec3d vec = local;
        if (this.mirror != null) {
            vec = VecHelper.mirror(vec, this.mirror);
        }
        if (this.rotationAxis != null) {
            vec = VecHelper.rotate(vec, this.angle, this.rotationAxis);
        }
        return vec;
    }

    public Vec3d applyWithoutOffset(Vec3d local) {
        Vec3d vec = local;
        if (this.mirror != null) {
            vec = VecHelper.mirrorCentered(vec, this.mirror);
        }
        if (this.rotationAxis != null) {
            vec = VecHelper.rotateCentered(vec, this.angle, this.rotationAxis);
        }
        return vec;
    }

    public Vec3d unapplyWithoutOffset(Vec3d global) {
        Vec3d vec = global;
        if (this.rotationAxis != null) {
            vec = VecHelper.rotateCentered(vec, -this.angle, this.rotationAxis);
        }
        if (this.mirror != null) {
            vec = VecHelper.mirrorCentered(vec, this.mirror);
        }
        return vec;
    }

    public Vec3d apply(Vec3d local) {
        return this.applyWithoutOffset(local).add(this.offset.getX(), this.offset.getY(),
            this.offset.getZ());
    }

    public BlockPos applyWithoutOffset(BlockPos local) {
        return toBlockPos(this.applyWithoutOffset(VecHelper.getCenterOf(local)));
    }

    public BlockPos apply(BlockPos local) {
        return this.applyWithoutOffset(local).add(this.offset);
    }

    public BlockPos unapply(BlockPos global) {
        return this.unapplyWithoutOffset(global.subtract(this.offset));
    }

    public BlockPos unapplyWithoutOffset(BlockPos global) {
        return toBlockPos(this.unapplyWithoutOffset(VecHelper.getCenterOf(global)));
    }

    public void apply(TileEntity blockEntity) {
        if (blockEntity instanceof TransformableBlockEntity transformable) {
            transformable.transform(blockEntity, this);
        }
    }

    public IBlockState apply(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof TransformableBlock transformable) {
            return transformable.transform(state, this);
        }

        if (this.mirror != null) {
            state = state.withMirror(this.mirror);
        }

        if (this.rotationAxis == null || this.rotationAxis == EnumFacing.Axis.Y) {
            return state.withRotation(this.rotation);
        }

        boolean halfTurn = this.rotation == Rotation.CLOCKWISE_180;

        if (block instanceof BlockStairs) {
            return this.transformStairs(state, halfTurn);
        }

        PropertyDirection facing = PropertyLookup.direction(state, "facing");
        if (facing != null && facing.getAllowedValues().size() == 6) {
            return state.withProperty(facing, this.rotateFacing(state.getValue(facing)));
        }

        PropertyEnum<EnumFacing.Axis> axis = PropertyLookup.axis(state, "axis");
        if (axis != null) {
            return state.withProperty(axis, this.rotateAxis(state.getValue(axis)));
        }

        if (!halfTurn) {
            return state;
        }

        // A horizontal facing lying along the rotation axis is unchanged by a half turn about it.
        if (facing != null && state.getValue(facing).getAxis() == this.rotationAxis) {
            return state;
        }

        state = state.withRotation(this.rotation);

        PropertyEnum<BlockSlab.EnumBlockHalf> half = slabHalf(state);
        if (half != null) {
            state = state.withProperty(half,
                state.getValue(half) == BlockSlab.EnumBlockHalf.BOTTOM
                    ? BlockSlab.EnumBlockHalf.TOP : BlockSlab.EnumBlockHalf.BOTTOM);
        }
        return state;
    }

    /**
     * A stair turned about a horizontal axis alternates between flipping its half and reversing
     * its facing, a quarter at a time.
     */
    protected IBlockState transformStairs(IBlockState state, boolean halfTurn) {
        if (state.getValue(BlockStairs.FACING).getAxis() == this.rotationAxis) {
            return halfTurn ? state.cycleProperty(BlockStairs.HALF) : state;
        }

        for (int turn = 0; turn < this.rotation.ordinal(); turn++) {
            EnumFacing direction = state.getValue(BlockStairs.FACING);
            BlockStairs.EnumHalf half = state.getValue(BlockStairs.HALF);
            boolean flip = direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                ^ half == BlockStairs.EnumHalf.BOTTOM
                ^ direction.getAxis() == EnumFacing.Axis.Z;
            state = flip ? state.cycleProperty(BlockStairs.HALF)
                : state.withProperty(BlockStairs.FACING, direction.getOpposite());
        }
        return state;
    }

    public EnumFacing mirrorFacing(EnumFacing facing) {
        return this.mirror == null ? facing : this.mirror.mirror(facing);
    }

    public EnumFacing.Axis rotateAxis(EnumFacing.Axis axis) {
        return this.rotateFacing(
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis)).getAxis();
    }

    /**
     * Turns a face a quarter at a time about the structure's axis. 1.12.2 spells the single
     * quarter turn {@code rotateAround}.
     */
    public EnumFacing rotateFacing(EnumFacing facing) {
        if (this.rotationAxis == null) {
            return facing;
        }
        for (int turn = 0; turn < this.rotation.ordinal(); turn++) {
            facing = facing.rotateAround(this.rotationAxis);
        }
        return facing;
    }

    @SuppressWarnings("unchecked")
    private static @Nullable PropertyEnum<BlockSlab.EnumBlockHalf> slabHalf(IBlockState state) {
        net.minecraft.block.properties.IProperty<?> property = PropertyLookup.find(state, "half");
        if (!(property instanceof PropertyEnum<?> enumProperty)
            || enumProperty.getValueClass() != BlockSlab.EnumBlockHalf.class) {
            return null;
        }
        return (PropertyEnum<BlockSlab.EnumBlockHalf>) enumProperty;
    }

    private static BlockPos toBlockPos(Vec3d vec) {
        return new BlockPos(Math.floor(vec.x), Math.floor(vec.y), Math.floor(vec.z));
    }
}

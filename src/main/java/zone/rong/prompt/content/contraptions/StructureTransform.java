/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.level.block.BlockStateTransform;
import zone.rong.prompt.api.contraption.MovedBlockTransformerRegistries;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * How a captured structure is placed back into the world: an offset, one rotation about one axis,
 * and an optional mirror.
 *
 * <p>Turning the block states themselves is {@link BlockStateTransform}'s job. What is here is
 * Create's own part: the anchor offset, and the hook that lets a block whose state vanilla cannot
 * describe generically transform itself through {@link TransformableBlock}.
 */
public class StructureTransform {

    /** A structure is never rotated about two axes at once, so one axis is enough. */
    public @Nullable EnumFacing.Axis rotationAxis;

    public BlockPos offset;
    public int angle;
    public Rotation rotation;
    public @Nullable Mirror mirror;

    private final BlockStateTransform blockTransform;

    public StructureTransform(BlockPos offset, int angle, @Nullable EnumFacing.Axis axis,
                              Rotation rotation, @Nullable Mirror mirror) {
        this.offset = offset;
        this.angle = angle;
        this.rotationAxis = axis;
        this.rotation = rotation;
        this.mirror = mirror;
        this.blockTransform = new BlockStateTransform(axis, rotation, mirror);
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
        this.blockTransform = new BlockStateTransform(this.rotationAxis, this.rotation, this.mirror);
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
        var transformer = MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS.get(blockEntity.getClass());
        if (transformer != null) {
            transformer.transform(blockEntity, this);
        } else if (blockEntity instanceof TransformableBlockEntity transformable) {
            transformable.transform(blockEntity, this);
        }
    }

    public IBlockState apply(IBlockState state) {
        Block block = state.getBlock();
        var transformer = MovedBlockTransformerRegistries.BLOCK_TRANSFORMERS.get(block);
        if (transformer != null) {
            return transformer.transform(state, this);
        }
        if (block instanceof TransformableBlock transformable) {
            return transformable.transform(state, this);
        }
        if (block instanceof AbstractBellBlock && this.rotationAxis == EnumFacing.Axis.Y) {
            if (state.getValue(AbstractBellBlock.ATTACHMENT) == AbstractBellBlock.Attachment.DOUBLE_WALL) {
                state = state.withProperty(AbstractBellBlock.ATTACHMENT,
                    AbstractBellBlock.Attachment.SINGLE_WALL);
            }
            return state.withProperty(AbstractBellBlock.FACING,
                this.rotation.rotate(state.getValue(AbstractBellBlock.FACING)));
        }
        return this.blockTransform.apply(state);
    }

    public EnumFacing mirrorFacing(EnumFacing facing) {
        return this.blockTransform.mirrorFacing(facing);
    }

    public EnumFacing.Axis rotateAxis(EnumFacing.Axis axis) {
        return this.blockTransform.rotateAxis(axis);
    }

    public EnumFacing rotateFacing(EnumFacing facing) {
        return this.blockTransform.rotateFacing(facing);
    }

    private static BlockPos toBlockPos(Vec3d vec) {
        return new BlockPos(Math.floor(vec.x), Math.floor(vec.y), Math.floor(vec.z));
    }
}

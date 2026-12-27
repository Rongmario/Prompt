/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level.block;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;

/**
 * Rotates and mirrors a block state about any axis.
 *
 * <p>{@link Block#withRotation} takes a {@link Rotation}, which is Y-only by construction, so a
 * structure tipped onto its side has no vanilla path. This fills that in: the Y case delegates to
 * vanilla, and the X and Z cases turn whatever direction or axis property the state declares, with
 * the awkward vanilla blocks special-cased.
 *
 * <p>A block whose state vanilla cannot describe generically is better off handling itself. Check
 * for your own interface before calling this.
 */
public class BlockStateTransform {

    public final @Nullable EnumFacing.Axis axis;
    public final Rotation rotation;
    public final @Nullable Mirror mirror;

    public BlockStateTransform(@Nullable EnumFacing.Axis axis, Rotation rotation,
                               @Nullable Mirror mirror) {
        this.axis = axis;
        this.rotation = rotation;
        this.mirror = mirror;
    }

    public IBlockState apply(IBlockState state) {
        if (this.mirror != null) {
            state = state.withMirror(this.mirror);
        }

        if (this.axis == null || this.axis == EnumFacing.Axis.Y) {
            return state.withRotation(this.rotation);
        }

        boolean halfTurn = this.rotation == Rotation.CLOCKWISE_180;

        if (state.getBlock() instanceof BlockStairs) {
            return this.transformStairs(state, halfTurn);
        }

        if (state.getBlock() instanceof BlockLever) {
            return this.transformLever(state);
        }

        IBlockState mounted = this.transformMounted(state);
        if (mounted != null) {
            return mounted;
        }

        PropertyDirection facing = PropertyLookup.direction(state, "facing");
        if (facing != null && facing.getAllowedValues().size() == 6) {
            return state.withProperty(facing, this.rotateFacing(state.getValue(facing)));
        }

        PropertyEnum<EnumFacing.Axis> stateAxis = PropertyLookup.axis(state, "axis");
        if (stateAxis != null && stateAxis.getAllowedValues().size() == 3) {
            return state.withProperty(stateAxis, this.rotateAxis(state.getValue(stateAxis)));
        }

        if (!halfTurn) {
            return state;
        }

        // A horizontal facing lying along the rotation axis is unchanged by a half turn about it.
        if (facing != null && state.getValue(facing).getAxis() == this.axis) {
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

    public EnumFacing mirrorFacing(EnumFacing facing) {
        return this.mirror == null ? facing : this.mirror.mirror(facing);
    }

    public EnumFacing.Axis rotateAxis(EnumFacing.Axis axis) {
        return this.rotateFacing(
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis)).getAxis();
    }

    /**
     * Turns a face a quarter at a time about this transform's axis. 1.12.2 spells the single
     * quarter turn {@code rotateAround}.
     */
    public EnumFacing rotateFacing(EnumFacing facing) {
        if (this.axis == null) {
            return facing;
        }
        for (int turn = 0; turn < this.rotation.ordinal(); turn++) {
            facing = facing.rotateAround(this.axis);
        }
        return facing;
    }

    private IBlockState transformLever(IBlockState state) {
        BlockLever.EnumOrientation orientation = state.getValue(BlockLever.FACING);
        EnumFacing top = switch (orientation) {
            case UP_X, DOWN_X -> EnumFacing.EAST;
            case UP_Z, DOWN_Z -> EnumFacing.SOUTH;
            default -> EnumFacing.UP;
        };
        return state.withProperty(BlockLever.FACING, BlockLever.EnumOrientation
            .forFacings(this.rotateFacing(orientation.getFacing()), this.rotateFacing(top)));
    }

    /**
     * Turns a block that says which of floor, wall or ceiling it is on by a {@code face} property.
     * On a wall {@code facing} points out of the wall. Otherwise it points the way the block's top
     * does. Null for any other block.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private @Nullable IBlockState transformMounted(IBlockState state) {
        IProperty face = PropertyLookup.find(state, "face");
        PropertyDirection facing = PropertyLookup.direction(state, "facing");
        if (face == null || facing == null || face.getAllowedValues().size() != 3
            || !face.parseValue("floor").isPresent() || !face.parseValue("wall").isPresent()
            || !face.parseValue("ceiling").isPresent()) {
            return null;
        }
        String mount = face.getName(state.getValue(face));
        EnumFacing out = switch (mount) {
            case "floor" -> EnumFacing.UP;
            case "ceiling" -> EnumFacing.DOWN;
            default -> state.getValue(facing);
        };
        EnumFacing top = mount.equals("wall") ? EnumFacing.UP : state.getValue(facing);
        out = this.rotateFacing(out);
        boolean wall = out.getAxis().isHorizontal();
        Comparable turned = (Comparable) face.parseValue(wall ? "wall" : out == EnumFacing.UP ? "floor" : "ceiling")
            .get();
        return state.withProperty(face, turned).withProperty(facing, wall ? out : this.rotateFacing(top));
    }

    /**
     * A stair turned about a horizontal axis alternates between flipping its half and reversing
     * its facing, a quarter at a time.
     */
    protected IBlockState transformStairs(IBlockState state, boolean halfTurn) {
        if (state.getValue(BlockStairs.FACING).getAxis() == this.axis) {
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

    @SuppressWarnings("unchecked")
    private static @Nullable PropertyEnum<BlockSlab.EnumBlockHalf> slabHalf(IBlockState state) {
        IProperty<?> property = PropertyLookup.find(state, "half");
        if (!(property instanceof PropertyEnum<?> enumProperty)
            || enumProperty.getValueClass() != BlockSlab.EnumBlockHalf.class) {
            return null;
        }
        return (PropertyEnum<BlockSlab.EnumBlockHalf>) enumProperty;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Where a link's two frequency slots sit on its face.
 */
public final class RedstoneLinkFrequencySlot {

    /** Create draws the slot at this scale and takes a click within 1/3.5 of it. */
    private static final double HIT_RADIUS = 0.4975D / 3.5D;

    private RedstoneLinkFrequencySlot() {}

    /** The slot as the item lying in it is drawn. */
    public static ValueBoxTransform transform(boolean second) {
        return new ValueBoxTransform() {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                return RedstoneLinkFrequencySlot.getLocalOffset(state, second);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                EnumFacing facing = state.getValue(RedstoneLinkBlock.FACING);
                if (facing.getAxis().isVertical()) {
                    rotateX(matrix, facing == EnumFacing.UP ? 90 : 270);
                } else {
                    rotateY(matrix, AngleHelper.horizontalAngle(facing) + 180);
                }
            }
        };
    }

    static boolean isHit(IBlockState state, boolean second, Vec3d hit) {
        return hit.distanceTo(getLocalOffset(state, second)) < HIT_RADIUS;
    }

    static Vec3d getLocalOffset(IBlockState state, boolean second) {
        EnumFacing facing = state.getValue(RedstoneLinkBlock.FACING);
        double along = (second ? 5.5D : 10.5D) / 16.0D;
        double out = 3.01D / 16.0D;
        return facing.getAxis().isVertical()
            ? VecHelper.rotateCentered(new Vec3d(0.5D, out, along),
                facing == EnumFacing.DOWN ? 180 : 0, EnumFacing.Axis.X)
            : VecHelper.rotateCentered(new Vec3d(0.5D, along, out),
                AngleHelper.horizontalAngle(facing), EnumFacing.Axis.Y);
    }
}

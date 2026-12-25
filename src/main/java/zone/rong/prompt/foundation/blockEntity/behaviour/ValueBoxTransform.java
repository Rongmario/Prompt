/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Where a value box sits on a block and which way it faces. Offsets are in blocks from the block's
 * corner. {@code side} is the face being looked at, which only sided slots care about.
 */
public abstract class ValueBoxTransform {

    public abstract @Nullable Vec3d getLocalOffset(IBlockState state, EnumFacing side);

    /** Turns the box to lie on its face. */
    public abstract void rotate(IBlockState state, EnumFacing side, Matrix4f matrix);

    public float getScale() {
        return 0.5F;
    }

    public boolean isSideActive(IBlockState state, EnumFacing side) {
        return true;
    }

    public boolean shouldRender(IBlockState state, EnumFacing side) {
        return this.isSideActive(state, side) && this.getLocalOffset(state, side) != null;
    }

    public boolean testHit(IBlockState state, EnumFacing side, Vec3d localHit) {
        if (!this.isSideActive(state, side)) {
            return false;
        }
        Vec3d offset = this.getLocalOffset(state, side);
        return offset != null && localHit.distanceTo(offset) < this.getScale() / 2;
    }

    /** Takes a matrix at the block's corner into the box's own space. */
    public void transform(IBlockState state, EnumFacing side, Matrix4f matrix) {
        Vec3d offset = this.getLocalOffset(state, side);
        matrix.translate((float) offset.x, (float) offset.y, (float) offset.z);
        this.rotate(state, side, matrix);
        matrix.scale(this.getScale());
    }

    protected static void rotateY(Matrix4f matrix, float degrees) {
        matrix.rotateY((float) Math.toRadians(degrees));
    }

    protected static void rotateX(Matrix4f matrix, float degrees) {
        matrix.rotateX((float) Math.toRadians(degrees));
    }

    /** A slot flat against whichever face is looked at, placed as on the south face. */
    public static class Sided extends ValueBoxTransform {

        private final Vec3d southOffset;

        public Sided(double x, double y, double z) {
            this.southOffset = new Vec3d(x / 16, y / 16, z / 16);
        }

        @Override
        public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
            Vec3d turned = VecHelper.rotateCentered(this.southOffset,
                AngleHelper.horizontalAngle(side), EnumFacing.Axis.Y);
            return VecHelper.rotateCentered(turned, AngleHelper.verticalAngle(side),
                EnumFacing.Axis.X);
        }

        @Override
        public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
            rotateY(matrix, AngleHelper.horizontalAngle(side) + 180);
            rotateX(matrix, side == EnumFacing.UP ? 90 : side == EnumFacing.DOWN ? 270 : 0);
        }
    }
}

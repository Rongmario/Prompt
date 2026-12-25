/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision;

import org.joml.Matrix3dc;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * A row-major 3x3 of doubles, which is the shape a rotation takes in the sweep test.
 *
 * <p>Cleanroom ships JOML, whose matrices are column-major and have no {@link Vec3d} bridge. The
 * sweep reads all nine elements in its inner loop and transforms vectors on every candidate, so
 * both would cost it. {@link #fromJoml} is there for callers who already hold a JOML matrix.
 *
 * <p>Every method mutates this matrix and returns it, because the collider reuses one.
 */
public class Matrix3d {

    public double m00, m01, m02;
    public double m10, m11, m12;
    public double m20, m21, m22;

    public Matrix3d asIdentity() {
        this.m00 = this.m11 = this.m22 = 1;
        this.m01 = this.m02 = this.m10 = this.m12 = this.m20 = this.m21 = 0;
        return this;
    }

    public Matrix3d asXRotation(float radians) {
        this.asIdentity();
        if (radians == 0) {
            return this;
        }
        double sin = MathHelper.sin(radians);
        double cos = MathHelper.cos(radians);
        this.m22 = this.m11 = cos;
        this.m21 = sin;
        this.m12 = -sin;
        return this;
    }

    public Matrix3d asYRotation(float radians) {
        this.asIdentity();
        if (radians == 0) {
            return this;
        }
        double sin = MathHelper.sin(radians);
        double cos = MathHelper.cos(radians);
        this.m00 = this.m22 = cos;
        this.m02 = sin;
        this.m20 = -sin;
        return this;
    }

    public Matrix3d asZRotation(float radians) {
        this.asIdentity();
        if (radians == 0) {
            return this;
        }
        double sin = MathHelper.sin(radians);
        double cos = MathHelper.cos(radians);
        this.m00 = this.m11 = cos;
        this.m01 = -sin;
        this.m10 = sin;
        return this;
    }

    public Matrix3d scale(double factor) {
        this.m00 *= factor;
        this.m11 *= factor;
        this.m22 *= factor;
        return this;
    }

    public Matrix3d multiply(Matrix3d other) {
        double new00 = this.m00 * other.m00 + this.m01 * other.m10 + this.m02 * other.m20;
        double new01 = this.m00 * other.m01 + this.m01 * other.m11 + this.m02 * other.m21;
        double new02 = this.m00 * other.m02 + this.m01 * other.m12 + this.m02 * other.m22;
        double new10 = this.m10 * other.m00 + this.m11 * other.m10 + this.m12 * other.m20;
        double new11 = this.m10 * other.m01 + this.m11 * other.m11 + this.m12 * other.m21;
        double new12 = this.m10 * other.m02 + this.m11 * other.m12 + this.m12 * other.m22;
        double new20 = this.m20 * other.m00 + this.m21 * other.m10 + this.m22 * other.m20;
        double new21 = this.m20 * other.m01 + this.m21 * other.m11 + this.m22 * other.m21;
        double new22 = this.m20 * other.m02 + this.m21 * other.m12 + this.m22 * other.m22;
        this.m00 = new00;
        this.m01 = new01;
        this.m02 = new02;
        this.m10 = new10;
        this.m11 = new11;
        this.m12 = new12;
        this.m20 = new20;
        this.m21 = new21;
        this.m22 = new22;
        return this;
    }

    public Vec3d transform(Vec3d vec) {
        return this.transform(vec.x, vec.y, vec.z);
    }

    public Vec3d transform(double x, double y, double z) {
        return new Vec3d(
            x * this.m00 + y * this.m01 + z * this.m02,
            x * this.m10 + y * this.m11 + z * this.m12,
            x * this.m20 + y * this.m21 + z * this.m22);
    }

    /** The inverse, for a rotation, since the transpose of an orthonormal matrix is its inverse. */
    public Vec3d transformTransposed(Vec3d vec) {
        return this.transformTransposed(vec.x, vec.y, vec.z);
    }

    public Vec3d transformTransposed(double x, double y, double z) {
        return new Vec3d(
            x * this.m00 + y * this.m10 + z * this.m20,
            x * this.m01 + y * this.m11 + z * this.m21,
            x * this.m02 + y * this.m12 + z * this.m22);
    }

    /** Reads a JOML matrix, whose storage is column-major, into this one. */
    public Matrix3d fromJoml(Matrix3dc joml) {
        this.m00 = joml.m00();
        this.m01 = joml.m10();
        this.m02 = joml.m20();
        this.m10 = joml.m01();
        this.m11 = joml.m11();
        this.m12 = joml.m21();
        this.m20 = joml.m02();
        this.m21 = joml.m12();
        this.m22 = joml.m22();
        return this;
    }
}

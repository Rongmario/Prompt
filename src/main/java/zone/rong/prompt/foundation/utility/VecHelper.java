/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.util.Random;
import javax.annotation.Nullable;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class VecHelper {

    public static final Vec3d CENTER_OF_ORIGIN = new Vec3d(0.5D, 0.5D, 0.5D);

    private VecHelper() {}

    public static Vec3d getCenterOf(BlockPos pos) {
        return new Vec3d(pos).add(CENTER_OF_ORIGIN);
    }

    /**
     * Rotates about the block's centre rather than its corner, which is what a structure needs so
     * a block ends up on a block boundary.
     */
    public static Vec3d rotateCentered(Vec3d vec, double degrees, EnumFacing.Axis axis) {
        return rotate(vec.subtract(CENTER_OF_ORIGIN), degrees, axis).add(CENTER_OF_ORIGIN);
    }

    public static Vec3d mirror(Vec3d vec, Mirror mirror) {
        return switch (mirror) {
            case LEFT_RIGHT -> new Vec3d(vec.x, vec.y, -vec.z);
            case FRONT_BACK -> new Vec3d(-vec.x, vec.y, vec.z);
            case NONE -> vec;
        };
    }

    public static Vec3d mirrorCentered(Vec3d vec, Mirror mirror) {
        return mirror(vec.subtract(CENTER_OF_ORIGIN), mirror).add(CENTER_OF_ORIGIN);
    }

    /**
     * Whether the vector points more towards that face than any other, which is how an actor asks
     * whether it is being dragged backwards.
     */
    public static boolean isVecPointingTowards(Vec3d vec, EnumFacing facing) {
        return EnumFacing.getFacingFromVector((float) vec.x, (float) vec.y, (float) vec.z) == facing;
    }

    /** The part of {@code vec} that lies along {@code onto}, zero when {@code onto} is zero. */
    /** Shortened to {@code maxLength} without changing direction. */
    public static Vec3d clamp(Vec3d vec, double maxLength) {
        return vec.lengthSquared() > maxLength * maxLength
            ? vec.normalize().scale(maxLength) : vec;
    }

    /**
     * Where a ray leaves a sphere, or null when it never enters it. The far intersection, which is
     * the one a coupling wants: the point along its rail at the right distance ahead.
     */
    public static @Nullable Vec3d intersectSphere(Vec3d origin, Vec3d lineDirection,
                                                  Vec3d sphereCenter, double radius) {
        if (lineDirection.equals(Vec3d.ZERO)) {
            return null;
        }
        Vec3d direction = lineDirection.lengthSquared() == 1 ? lineDirection
            : lineDirection.normalize();

        Vec3d diff = origin.subtract(sphereCenter);
        double lineDotDiff = direction.dotProduct(diff);
        double delta = lineDotDiff * lineDotDiff - (diff.lengthSquared() - radius * radius);
        if (delta < 0) {
            return null;
        }
        return origin.add(direction.scale(-lineDotDiff + Math.sqrt(delta)));
    }

    public static Vec3d project(Vec3d vec, Vec3d onto) {
        double lengthSquared = onto.lengthSquared();
        return lengthSquared == 0 ? Vec3d.ZERO : onto.scale(vec.dotProduct(onto) / lengthSquared);
    }

    /** A point up to the radius away along each axis. */
    public static Vec3d offsetRandomly(Vec3d vec, Random random, float radius) {
        return vec.add((random.nextFloat() - 0.5F) * 2 * radius, (random.nextFloat() - 0.5F) * 2 * radius,
            (random.nextFloat() - 0.5F) * 2 * radius);
    }

    public static Vec3d rotate(Vec3d vec, double degrees, EnumFacing.Axis axis) {
        if (degrees == 0 || vec == Vec3d.ZERO) {
            return vec;
        }

        float angle = (float) (degrees / 180.0F * Math.PI);
        double sin = MathHelper.sin(angle);
        double cos = MathHelper.cos(angle);
        double x = vec.x;
        double y = vec.y;
        double z = vec.z;

        return switch (axis) {
            case X -> new Vec3d(x, y * cos - z * sin, z * cos + y * sin);
            case Y -> new Vec3d(x * cos + z * sin, y, z * cos - x * sin);
            case Z -> new Vec3d(x * cos - y * sin, y * cos + x * sin, z);
        };
    }

    /**
     * Where two lines cross, as the distance along each from its own start. Null when they run
     * parallel. Flattened onto the plane the axis names, because track lies on the ground and two
     * lines in three dimensions almost never meet exactly.
     */
    public static @Nullable double[] intersect(Vec3d start1, Vec3d start2, Vec3d direction1,
                                               Vec3d direction2, EnumFacing.Axis plane) {
        Vec3d p1 = flatten(start1, plane);
        Vec3d p2 = flatten(start2, plane);
        Vec3d r = flatten(direction1, plane);
        Vec3d s = flatten(direction2, plane);

        double rcs = r.x * s.z - r.z * s.x;
        if (Math.abs(rcs) < 1.0E-5D) {
            return null;
        }

        Vec3d diff = p2.subtract(p1);
        Vec3d rOverRcs = r.scale(1 / rcs);
        Vec3d sOverRcs = s.scale(1 / rcs);
        return new double[] {
            diff.x * sOverRcs.z - diff.z * sOverRcs.x,
            diff.x * rOverRcs.z - diff.z * rOverRcs.x,
        };
    }

    /** A point on the cubic bezier from {@code p1} to {@code p2} with handles {@code q1}, {@code q2}. */
    public static Vec3d bezier(Vec3d p1, Vec3d p2, Vec3d q1, Vec3d q2, double t) {
        double u = 1 - t;
        return p1.scale(u * u * u)
            .add(q1.scale(3 * u * u * t))
            .add(q2.scale(3 * u * t * t))
            .add(p2.scale(t * t * t));
    }

    public static Vec3d bezierDerivative(Vec3d p1, Vec3d p2, Vec3d q1, Vec3d q2, double t) {
        double u = 1 - t;
        return q1.subtract(p1).scale(3 * u * u)
            .add(q2.subtract(q1).scale(6 * u * t))
            .add(p2.subtract(q2).scale(3 * t * t));
    }

    public static Vec3d slerp(double t, Vec3d from, Vec3d to) {
        double theta = Math.acos(MathHelper.clamp(from.dotProduct(to), -1, 1));
        if (theta < 1.0E-5D) {
            return from;
        }
        return from.scale(Math.sin((1 - t) * theta))
            .add(to.scale(Math.sin(t * theta)))
            .scale(1 / Math.sin(theta));
    }

    private static Vec3d flatten(Vec3d vec, EnumFacing.Axis plane) {
        return switch (plane) {
            case X -> new Vec3d(vec.y, 0, vec.z);
            case Y -> vec;
            case Z -> new Vec3d(vec.x, 0, vec.y);
        };
    }
}

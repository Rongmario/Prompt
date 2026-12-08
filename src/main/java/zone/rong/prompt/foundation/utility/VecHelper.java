/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.utility;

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
    public static Vec3d project(Vec3d vec, Vec3d onto) {
        double lengthSquared = onto.lengthSquared();
        return lengthSquared == 0 ? Vec3d.ZERO : onto.scale(vec.dotProduct(onto) / lengthSquared);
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
}

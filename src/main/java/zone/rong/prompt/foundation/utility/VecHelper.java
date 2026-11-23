/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class VecHelper {

    private VecHelper() {}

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

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.util.EnumFacing;

/**
 * Catnip's angle conversions.
 */
public final class AngleHelper {

    private AngleHelper() {}

    /**
     * Not {@code EnumFacing#getHorizontalAngle}, which is the same value except on the X axis.
     * Catnip negates that one so a model turned by this angle faces east when east is asked for
     * rather than west.
     */
    public static float horizontalAngle(EnumFacing facing) {
        if (facing.getAxis().isVertical()) {
            return 0;
        }
        float angle = facing.getHorizontalAngle();
        return facing.getAxis() == EnumFacing.Axis.X ? -angle : angle;
    }

    public static float verticalAngle(EnumFacing facing) {
        return facing == EnumFacing.UP ? -90.0F : facing == EnumFacing.DOWN ? 90.0F : 0.0F;
    }

    public static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}

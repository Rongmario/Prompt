/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;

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

    /**
     * Interpolates the short way round, so a wheel passing 360 does not spin backwards.
     */
    public static float angleLerp(double progress, float current, float target) {
        return current + shortestAngleDiff(current, target) * (float) progress;
    }

    /** The signed turn from one angle to another, in (-180, 180]. */
    public static float shortestAngleDiff(double current, double target) {
        return (float) ((((target % 360.0D - current % 360.0D) % 360.0D) + 540.0D) % 360.0D - 180.0D);
    }

    /**
     * A half turn can be taken either way round, so {@code hint} picks the one that keeps turning
     * the way the carrier is already moving.
     */
    public static float shortestAngleDiff(double current, double target, float hint) {
        float diff = shortestAngleDiff(current, target);
        if (MathHelper.epsilonEquals(Math.abs(diff), 180.0F)
            && Math.signum(diff) != Math.signum(hint)) {
            return diff + 360.0F * Math.signum(hint);
        }
        return diff;
    }

    public static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/**
 * What modern Minecraft's {@code Direction.Axis#choose} does, which 1.12.2's enum has no method for.
 */
public final class AxisHelper {

    public static final EnumFacing.Axis[] AXES = EnumFacing.Axis.values();

    public static final EnumFacing[] DIRECTIONS = EnumFacing.values();

    private AxisHelper() {}

    public static int choose(EnumFacing.Axis axis, int x, int y, int z) {
        return switch (axis) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    public static int choose(EnumFacing.Axis axis, BlockPos pos) {
        return choose(axis, pos.getX(), pos.getY(), pos.getZ());
    }

    public static float choose(EnumFacing.Axis axis, float x, float y, float z) {
        return switch (axis) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    /**
     * The sum of the absolute components, which is how far away a position is in block steps.
     */
    public static int manhattan(BlockPos pos) {
        return Math.abs(pos.getX()) + Math.abs(pos.getY()) + Math.abs(pos.getZ());
    }

    public static int lengthSquared(BlockPos pos) {
        return pos.getX() * pos.getX() + pos.getY() * pos.getY() + pos.getZ() * pos.getZ();
    }
}

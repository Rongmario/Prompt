/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

public final class ColorHelper {

    private ColorHelper() {}

    /** Blends two RGB colours, from all of the first at 0 to all of the second at 1. */
    public static int mix(int first, int second, float weight) {
        return mixChannel(first, second, weight, 16) | mixChannel(first, second, weight, 8)
            | mixChannel(first, second, weight, 0);
    }

    private static int mixChannel(int first, int second, float weight, int shift) {
        int from = first >> shift & 0xFF;
        int to = second >> shift & 0xFF;
        return (int) (from + (to - from) * weight) << shift;
    }
}

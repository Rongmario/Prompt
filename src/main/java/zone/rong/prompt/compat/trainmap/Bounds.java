/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

/** The blocks a map has on screen, with a margin. */
record Bounds(double left, double top, double right, double bottom) {

    boolean contains(double x, double z) {
        return x >= this.left && x <= this.right && z >= this.top && z <= this.bottom;
    }
}

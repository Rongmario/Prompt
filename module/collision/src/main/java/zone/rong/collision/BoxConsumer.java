/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.collision;

/**
 * Receives a box as its two corners.
 *
 * <p>Declared here rather than alongside the shape classes that produce boxes, so this module
 * depends on nothing but Minecraft. A shape implementation takes this as a parameter instead.
 */
@FunctionalInterface
public interface BoxConsumer {

    void accept(double x1, double y1, double z1, double x2, double y2, double z2);
}

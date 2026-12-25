/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision;

import net.minecraft.util.math.Vec3d;

/**
 * What one sweep found.
 *
 * <p>Two kinds of answer come back together. {@link #response} is how far the box has to be pushed
 * out of boxes it already overlaps, and {@link #temporalResponse} is the fraction of its motion it
 * may travel before it starts to. Both can be set at once, and a caller applies both.
 */
public class SweepResult {

    /** The box is resting on something, which is what makes an entity stand rather than fall. */
    public boolean surfaceCollision;

    public Vec3d response = Vec3d.ZERO;

    public Vec3d normal = Vec3d.ZERO;

    /** Where the deepest contact is, relative to the box's centre. */
    public Vec3d location = Vec3d.ZERO;

    /** In {@code [0, 1]}. One means the whole motion is free. */
    public double temporalResponse = 1;
}

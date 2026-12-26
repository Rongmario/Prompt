/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import net.minecraft.util.math.BlockPos;

/** A point on a curve, named by the far end of the curve and a segment along it. */
public record BezierTrackPointLocation(BlockPos curveTarget, int segment) {}

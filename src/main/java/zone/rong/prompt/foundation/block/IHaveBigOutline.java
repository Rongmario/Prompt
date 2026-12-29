/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.block;

/**
 * A block with parts outside its own cell. Its {@code collisionRayTrace} has to hit them, and
 * {@code BigOutlines} asks it even while the crosshair's ray only passes a neighbouring cell.
 */
public interface IHaveBigOutline {}

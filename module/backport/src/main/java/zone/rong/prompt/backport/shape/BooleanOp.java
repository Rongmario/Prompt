/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.shape;

/**
 * How two shapes combine, as modern Minecraft's {@code BooleanOp} does.
 */
public enum BooleanOp {

    /** Everything in either shape. */
    OR,

    /** Everything in both shapes. */
    AND,

    /** Everything in the first shape that is not in the second. */
    ONLY_FIRST,

    /** Everything in the second shape that is not in the first. */
    ONLY_SECOND,

    /** Everything in exactly one of the two shapes. */
    NOT_SAME,

    /** Everything in neither, which is always empty for bounded shapes. */
    NOT_OR

}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

/**
 * How strictly an extraction honours the amount asked for.
 */
public enum ExtractionCountMode {
    /** Take whatever is there, up to the amount. */
    UPTO,
    /** Take nothing unless the full amount is available. */
    EXACTLY
}

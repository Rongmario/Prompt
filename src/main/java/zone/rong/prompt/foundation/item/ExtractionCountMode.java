/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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

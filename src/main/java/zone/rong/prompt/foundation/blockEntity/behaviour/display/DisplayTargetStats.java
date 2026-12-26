/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

/** For a book, a row is a page and may hold line breaks. */
public record DisplayTargetStats(int maxRows, int maxColumns, boolean book) {

    public DisplayTargetStats(int maxRows, int maxColumns) {
        this(maxRows, maxColumns, false);
    }
}

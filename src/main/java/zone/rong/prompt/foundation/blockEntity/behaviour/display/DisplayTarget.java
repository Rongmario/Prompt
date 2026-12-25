/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.List;

/**
 * Something a display link can write to.
 */
public abstract class DisplayTarget {

    /** Whether this target can take whatever sits at the context's target position. */
    public abstract boolean isValidFor(DisplayLinkContext context);

    public abstract void acceptText(int line, List<String> text, DisplayLinkContext context);

    public abstract DisplayTargetStats provideStats(DisplayLinkContext context);
}

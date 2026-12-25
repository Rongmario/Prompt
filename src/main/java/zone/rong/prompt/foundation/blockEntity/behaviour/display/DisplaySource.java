/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.List;

/**
 * Something a display link can read. Create lets each source carry its own configuration from a
 * screen; here a source is a plain reader with a name and a refresh rate.
 */
public abstract class DisplaySource {

    private final String name;

    protected DisplaySource(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    /** Whether this source can read whatever sits at the context's source position. */
    public abstract boolean isValidFor(DisplayLinkContext context);

    public abstract List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats);

    public int getPassiveRefreshTicks() {
        return 100;
    }
}

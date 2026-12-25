/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import java.util.Locale;

/** Which hand of a clockwork bearing reads which part of the time. */
public enum ClockHands {

    HOUR_FIRST,
    MINUTE_FIRST,
    HOUR_FIRST_24;

    public ClockHands next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String translationKey() {
        return "contraptions.clockwork." + this.name().toLowerCase(Locale.ROOT);
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.bearing;

/** Which hand of a clockwork bearing reads which part of the time. */
public enum ClockHands {

    HOUR_FIRST("Hour first"),
    MINUTE_FIRST("Minute first"),
    HOUR_FIRST_24("Hour first, 24h");

    private final String description;

    ClockHands(String description) {
        this.description = description;
    }

    public ClockHands next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String description() {
        return this.description;
    }
}

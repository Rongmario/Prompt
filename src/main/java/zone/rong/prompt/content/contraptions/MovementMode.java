/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import java.util.Locale;

/**
 * What a sliding mover does when it runs out of travel: put the structure back wherever it stopped,
 * put it back only at the position it started from, or hold it in the air indefinitely.
 */
public enum MovementMode {

    MOVE_PLACE,
    MOVE_PLACE_RETURNED,
    MOVE_NEVER_PLACE;

    public MovementMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String translationKey() {
        return "contraptions.movement_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}

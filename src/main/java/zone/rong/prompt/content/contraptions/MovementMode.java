/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

/**
 * What a sliding mover does when it runs out of travel: put the structure back wherever it stopped,
 * put it back only at the position it started from, or hold it in the air indefinitely.
 */
public enum MovementMode {

    MOVE_PLACE("Place at end"),
    MOVE_PLACE_RETURNED("Place when returned"),
    MOVE_NEVER_PLACE("Never place");

    private final String description;

    MovementMode(String description) {
        this.description = description;
    }

    public MovementMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String description() {
        return this.description;
    }
}

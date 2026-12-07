/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

/**
 * What a bearing does when it is told to stop: put the structure back at whatever angle it reached,
 * only when it is near the angle it started at, or never.
 */
public enum RotationMode {

    ROTATE_PLACE("Place at angle"),
    ROTATE_PLACE_RETURNED("Place when returned"),
    ROTATE_NEVER_PLACE("Never place");

    private final String description;

    RotationMode(String description) {
        this.description = description;
    }

    public RotationMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String description() {
        return this.description;
    }
}

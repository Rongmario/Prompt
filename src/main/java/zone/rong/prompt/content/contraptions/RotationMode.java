/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import java.util.Locale;

/**
 * What a bearing does when it is told to stop: put the structure back at whatever angle it reached,
 * only when it is near the angle it started at, or never.
 */
public enum RotationMode {

    ROTATE_PLACE,
    ROTATE_PLACE_RETURNED,
    ROTATE_NEVER_PLACE;

    public RotationMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String translationKey() {
        return "contraptions.movement_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}

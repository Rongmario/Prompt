/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import zone.rong.prompt.content.processing.burner.HeatLevel;

/**
 * How hot the burner under a basin has to run for a recipe.
 */
public enum HeatCondition {

    NONE, HEATED, SUPERHEATED;

    public boolean testBlazeBurner(HeatLevel level) {
        return switch (this) {
            case NONE -> true;
            case HEATED -> level.isAtLeast(HeatLevel.FADING);
            case SUPERHEATED -> level == HeatLevel.SEETHING;
        };
    }
}

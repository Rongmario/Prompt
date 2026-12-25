/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

/**
 * What the settings board offers.
 *
 * @param title   a language key
 * @param rows    a language key per row
 * @param label   the text the cursor shows, a language key or plain text
 * @param options set when each value is a named option with an icon, in which case the label is
 *                taken from it
 */
public record ValueSettingsBoard(String title, int maxValue, int milestoneInterval,
                                 List<String> rows, Function<ValueSettings, String> label,
                                 @Nullable INamedIconOptions[] options) {

    public ValueSettingsBoard(String title, int maxValue, int milestoneInterval, List<String> rows,
                              Function<ValueSettings, String> label) {
        this(title, maxValue, milestoneInterval, rows, label, null);
    }
}

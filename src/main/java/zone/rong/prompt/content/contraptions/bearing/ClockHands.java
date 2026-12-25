/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.Locale;

/** Which hand of a clockwork bearing reads which part of the time. */
public enum ClockHands implements INamedIconOptions {

    HOUR_FIRST(AllIcons.I_HOUR_HAND_FIRST),
    MINUTE_FIRST(AllIcons.I_MINUTE_HAND_FIRST),
    HOUR_FIRST_24(AllIcons.I_HOUR_HAND_FIRST_24);

    private final AllIcons icon;

    ClockHands(AllIcons icon) {
        this.icon = icon;
    }

    @Override
    public int iconColumn() {
        return this.icon.iconX / AllIcons.ICON_SIZE;
    }

    @Override
    public int iconRow() {
        return this.icon.iconY / AllIcons.ICON_SIZE;
    }

    @Override
    public String getTranslationKey() {
        return "prompt.contraptions.clockwork." + this.name().toLowerCase(Locale.ROOT);
    }
}

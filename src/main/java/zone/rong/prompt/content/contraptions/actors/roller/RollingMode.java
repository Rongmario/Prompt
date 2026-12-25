/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import java.util.Locale;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;

public enum RollingMode implements INamedIconOptions {

    TUNNEL_PAVE(AllIcons.I_ROLLER_PAVE),
    STRAIGHT_FILL(AllIcons.I_ROLLER_FILL),
    WIDE_FILL(AllIcons.I_ROLLER_WIDE_FILL);

    private final AllIcons icon;

    RollingMode(AllIcons icon) {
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
        return "prompt.contraptions.roller_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}

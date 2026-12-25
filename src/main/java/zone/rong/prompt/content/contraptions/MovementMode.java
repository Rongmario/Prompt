/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.Locale;

/**
 * What a sliding mover does when it runs out of travel: put the structure back wherever it stopped,
 * put it back only at the position it started from, or hold it in the air indefinitely.
 */
public enum MovementMode implements INamedIconOptions {

    MOVE_PLACE(AllIcons.I_MOVE_PLACE),
    MOVE_PLACE_RETURNED(AllIcons.I_MOVE_PLACE_RETURNED),
    MOVE_NEVER_PLACE(AllIcons.I_MOVE_NEVER_PLACE);

    private final AllIcons icon;

    MovementMode(AllIcons icon) {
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
        return "prompt.contraptions.movement_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}

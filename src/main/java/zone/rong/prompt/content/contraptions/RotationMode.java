/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.Locale;

/**
 * What a bearing does when it is told to stop: put the structure back at whatever angle it reached,
 * only when it is near the angle it started at, or never.
 */
public enum RotationMode implements INamedIconOptions {

    ROTATE_PLACE(AllIcons.I_ROTATE_PLACE),
    ROTATE_PLACE_RETURNED(AllIcons.I_ROTATE_PLACE_RETURNED),
    ROTATE_NEVER_PLACE(AllIcons.I_ROTATE_NEVER_PLACE);

    private final AllIcons icon;

    RotationMode(AllIcons icon) {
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

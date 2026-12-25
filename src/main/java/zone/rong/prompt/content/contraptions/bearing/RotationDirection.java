/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.Locale;

public enum RotationDirection implements INamedIconOptions {

    CLOCKWISE(AllIcons.I_REFRESH),
    COUNTER_CLOCKWISE(AllIcons.I_ROTATE_CCW);

    private final AllIcons icon;

    RotationDirection(AllIcons icon) {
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
        return "prompt.generic." + this.name().toLowerCase(Locale.ROOT);
    }
}

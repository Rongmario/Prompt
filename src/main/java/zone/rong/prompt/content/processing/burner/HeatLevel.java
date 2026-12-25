/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import java.util.Locale;
import net.minecraft.util.IStringSerializable;

/**
 * How hot a blaze burner is running.
 */
public enum HeatLevel implements IStringSerializable {

    NONE, SMOULDERING, FADING, KINDLED, SEETHING;

    public static HeatLevel byIndex(int index) {
        return values()[Math.max(0, Math.min(values().length - 1, index))];
    }

    public boolean isAtLeast(HeatLevel level) {
        return this.ordinal() >= level.ordinal();
    }

    @Override
    public String getName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}

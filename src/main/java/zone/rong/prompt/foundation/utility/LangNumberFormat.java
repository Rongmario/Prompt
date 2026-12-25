/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Writes numbers the way the player's language does. Mirrors Catnip's {@code LangNumberFormat}.
 *
 * <p>{@link NumberFormat} is not thread safe, and both sides of a singleplayer game format numbers.
 */
public final class LangNumberFormat {

    private static NumberFormat format = NumberFormat.getNumberInstance(Locale.ROOT);

    private LangNumberFormat() {}

    public static synchronized void update(Locale locale) {
        format = NumberFormat.getInstance(locale);
        format.setMaximumFractionDigits(2);
        format.setMinimumFractionDigits(0);
        format.setGroupingUsed(true);
    }

    public static synchronized String format(double number) {
        // Anything this small would otherwise come out as "-0".
        double shown = Math.abs(number) < 1.0E-5D ? 0.0D : number;
        return format.format(shown).replace('\u00A0', ' ');
    }
}

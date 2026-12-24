/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.utility;

import java.util.Locale;

/** Catnip's {@code Lang}, which turns names into the ids translation keys are built from. */
public class Lang {

    protected Lang() {}

    public static String asId(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public static String nonPluralId(String name) {
        String id = asId(name);
        return id.endsWith("s") ? id.substring(0, id.length() - 1) : id;
    }

    public static LangBuilder builder(String namespace) {
        return new LangBuilder(namespace);
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.item.EnumDyeColor;

/**
 * Create's colour names, which are modern Minecraft's. 1.12.2 still calls light gray "silver", and
 * every Create asset path spells it "light_gray", so the two have to be translated.
 */
public final class DyeNames {

    private DyeNames() {}

    public static String of(EnumDyeColor color) {
        return color == EnumDyeColor.SILVER ? "light_gray" : color.getName();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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

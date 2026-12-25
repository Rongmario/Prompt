/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** What each player sets for themselves, with Create's names, defaults and ranges. */
public final class ClientConfig {

    private static final String CLIENT = "client";
    private static final String OVERLAY = "client.goggleOverlay";

    public static float FAN_PARTICLE_DENSITY;

    public static boolean ROTATE_WHEN_SEATED;

    public static boolean ENABLE_OVERSTRESSED_TOOLTIP;

    public static boolean OVERLAY_CUSTOM_COLOR;
    public static int OVERLAY_BACKGROUND_COLOR;
    public static int OVERLAY_BORDER_COLOR_TOP;
    public static int OVERLAY_BORDER_COLOR_BOTTOM;

    public static int OVERLAY_OFFSET_X;
    public static int OVERLAY_OFFSET_Y;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private ClientConfig() {}

    static void load(Configuration config) {
        FAN_PARTICLE_DENSITY = config.getFloat("fanParticleDensity", CLIENT, 0.5F, 0, 1,
            "Higher density means more spawned particles.");

        ROTATE_WHEN_SEATED = config.getBoolean("rotateWhenSeated", CLIENT, true,
            "Turn the view with the structure you sit on.");

        OVERLAY_OFFSET_X = config.getInt("overlayOffsetX", OVERLAY,
            20, Integer.MIN_VALUE, Integer.MAX_VALUE,
            "Offset the overlay from goggle information by this many pixels on the X axis.");
        OVERLAY_OFFSET_Y = config.getInt("overlayOffsetY", OVERLAY,
            0, Integer.MIN_VALUE, Integer.MAX_VALUE,
            "Offset the overlay from goggle information by this many pixels on the Y axis.");
        OVERLAY_CUSTOM_COLOR = config.getBoolean("customColorsOverlay", OVERLAY, false,
            "Colour the overlay with the three colours below.");
        OVERLAY_BACKGROUND_COLOR = config.getInt("customBackgroundOverlay", OVERLAY,
            0xF0100010, Integer.MIN_VALUE, Integer.MAX_VALUE, "Background of the overlay, as ARGB.");
        OVERLAY_BORDER_COLOR_TOP = config.getInt("customBorderTopOverlay", OVERLAY,
            0x505000FF, Integer.MIN_VALUE, Integer.MAX_VALUE, "Top of the overlay's border, as ARGB.");
        OVERLAY_BORDER_COLOR_BOTTOM = config.getInt("customBorderBotOverlay", OVERLAY,
            0x5028007F, Integer.MIN_VALUE, Integer.MAX_VALUE,
            "Bottom of the overlay's border, as ARGB.");
        ENABLE_OVERSTRESSED_TOOLTIP = config.getBoolean("enableOverstressedTooltip", CLIENT, true,
            "Explain an overstressed network to anyone looking at it.");
    }
}

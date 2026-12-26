/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import java.util.Arrays;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.common.config.Configuration;

/** What each player sets for themselves, with Create's names, defaults and ranges. */
public final class ClientConfig {

    private static final String CLIENT = "client";
    private static final String OVERLAY = "client.goggleOverlay";

    /** Which way typing carries between the stock keeper's search box and the recipe viewer's. */
    public enum SearchSync {
        SYNC_BOTH,
        SYNC_FROM_JEI,
        SYNC_FROM_STOCK_KEEPER,
        NONE
    }

    private static Configuration file;

    public static SearchSync SYNC_RECIPE_VIEWER_SEARCH;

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

    public static void cycleSearchSync() {
        SearchSync[] modes = SearchSync.values();
        SYNC_RECIPE_VIEWER_SEARCH = modes[(SYNC_RECIPE_VIEWER_SEARCH.ordinal() + 1) % modes.length];
        searchSync(file).set(SYNC_RECIPE_VIEWER_SEARCH.name());
        file.save();
    }

    private static Property searchSync(Configuration config) {
        return config.get(CLIENT, "syncRecipeViewerSearch", SearchSync.SYNC_BOTH.name(),
            "SYNC_BOTH, SYNC_FROM_JEI, SYNC_FROM_STOCK_KEEPER or NONE.",
            Arrays.stream(SearchSync.values()).map(Enum::name).toArray(String[]::new));
    }

    static void load(Configuration config) {
        file = config;
        String sync = searchSync(config).getString();
        SYNC_RECIPE_VIEWER_SEARCH = Arrays.stream(SearchSync.values())
            .filter(mode -> mode.name().equalsIgnoreCase(sync))
            .findFirst().orElse(SearchSync.SYNC_BOTH);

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

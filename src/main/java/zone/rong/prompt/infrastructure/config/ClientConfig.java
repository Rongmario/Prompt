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

    public enum TrainMapTheme {
        RED,
        GREY,
        WHITE
    }

    private static Configuration file;

    public static SearchSync SYNC_RECIPE_VIEWER_SEARCH;

    public static float FAN_PARTICLE_DENSITY;

    public static boolean ROTATE_WHEN_SEATED;

    public static boolean ENABLE_AMBIENT_SOUNDS;
    public static float AMBIENT_VOLUME_CAP;

    public static boolean ENABLE_OVERSTRESSED_TOOLTIP;

    public static boolean RAINBOW_DEBUG;

    public static boolean SHOW_TRACK_GRAPH_ON_F3;

    public static boolean OVERLAY_CUSTOM_COLOR;
    public static int OVERLAY_BACKGROUND_COLOR;
    public static int OVERLAY_BORDER_COLOR_TOP;
    public static int OVERLAY_BORDER_COLOR_BOTTOM;

    public static int OVERLAY_OFFSET_X;
    public static int OVERLAY_OFFSET_Y;

    public static boolean SHOW_TRAIN_MAP_OVERLAY;
    public static float MOUNTED_ZOOM;
    public static TrainMapTheme TRAIN_MAP_THEME;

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

    public static void toggleTrainMapOverlay() {
        SHOW_TRAIN_MAP_OVERLAY = !SHOW_TRAIN_MAP_OVERLAY;
        trainMapOverlay(file).set(SHOW_TRAIN_MAP_OVERLAY);
        file.save();
    }

    private static Property trainMapOverlay(Configuration config) {
        return config.get(CLIENT, "showTrainMapOverlay", true,
            "Draw the train network over the map of JourneyMap or Xaero's World Map.");
    }

    public static void saveOverlayOffset() {
        overlayOffsetX(file).set(OVERLAY_OFFSET_X);
        overlayOffsetY(file).set(OVERLAY_OFFSET_Y);
        file.save();
    }

    public static void resetOverlayOffset() {
        OVERLAY_OFFSET_X = overlayOffsetX(file).setToDefault().getInt();
        OVERLAY_OFFSET_Y = overlayOffsetY(file).setToDefault().getInt();
        file.save();
    }

    private static Property overlayOffsetX(Configuration config) {
        return config.get(OVERLAY, "overlayOffsetX", 20,
            "Offset the overlay from goggle information by this many pixels on the X axis.",
            Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    private static Property overlayOffsetY(Configuration config) {
        return config.get(OVERLAY, "overlayOffsetY", 0,
            "Offset the overlay from goggle information by this many pixels on the Y axis.",
            Integer.MIN_VALUE, Integer.MAX_VALUE);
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

        ENABLE_AMBIENT_SOUNDS = config.getBoolean("enableAmbientSounds", CLIENT, true,
            "Make cogs rumble and machines clatter.");
        AMBIENT_VOLUME_CAP = config.getFloat("ambientVolumeCap", CLIENT, 0.1F, 0, 1,
            "Maximum volume modifier of ambient noise.");

        SHOW_TRAIN_MAP_OVERLAY = trainMapOverlay(config).getBoolean();
        MOUNTED_ZOOM = config.getFloat("mountedZoomMultiplier", CLIENT, 3, 0, Float.MAX_VALUE,
            "How far away the camera zooms when seated on a train.");
        String theme = config.getString("trainMapColorTheme", CLIENT, TrainMapTheme.RED.name(),
            "Colour of the tracks on a map: RED, GREY or WHITE.");
        TRAIN_MAP_THEME = Arrays.stream(TrainMapTheme.values())
            .filter(each -> each.name().equalsIgnoreCase(theme))
            .findFirst().orElse(TrainMapTheme.RED);

        OVERLAY_OFFSET_X = overlayOffsetX(config).getInt();
        OVERLAY_OFFSET_Y = overlayOffsetY(config).getInt();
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
        RAINBOW_DEBUG = config.getBoolean("rainbowDebug", CLIENT, false,
            "While the F3 screen is open, colour each kinetic network and outline where the one looked at"
                + " takes its rotation from.");
        SHOW_TRACK_GRAPH_ON_F3 = config.getBoolean("showTrackGraphOnF3", CLIENT, false,
            "While the F3 screen is open, draw the nodes and edges of nearby railways.");
    }
}

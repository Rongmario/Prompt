/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The fluid settings, with Create's names and defaults. */
public final class FluidsConfig {

    private static final String FLUIDS = "fluids";

    /** In millibuckets, where the file counts buckets. */
    public static int FLUID_TANK_CAPACITY;
    public static int FLUID_TANK_MAX_HEIGHT;
    public static int MECHANICAL_PUMP_RANGE;
    public static int HOSE_PULLEY_RANGE;
    public static int HOSE_PULLEY_BLOCK_THRESHOLD;
    public static boolean FILL_INFINITE;
    public static String[] BOTTOMLESS_FLUIDS;
    public static boolean FILL_PLACES_SOURCES;
    public static boolean PIPES_PLACE_FLUID_SOURCE_BLOCKS;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private FluidsConfig() {}

    static void load(Configuration config) {
        // The two limits keep the volume of the tallest tank inside an int.
        FLUID_TANK_CAPACITY = 1000 * config.getInt("fluidTankCapacity", FLUIDS, 8, 1, 8000,
            "[in Buckets] The amount of liquid a tank can hold per block.");
        FLUID_TANK_MAX_HEIGHT = config.getInt("fluidTankMaxHeight", FLUIDS, 32, 1, 256,
            "[in Blocks] The maximum height a fluid tank can reach.");
        MECHANICAL_PUMP_RANGE = config.getInt("mechanicalPumpRange", FLUIDS, 16, 1, 512,
            "[in Blocks] The maximum distance a pump can push or pull liquids on either side.");
        HOSE_PULLEY_RANGE = config.getInt("hosePulleyRange", FLUIDS, 128, 1, 1024,
            "[in Blocks] The maximum distance a hose pulley can draw fluid blocks from.");
        HOSE_PULLEY_BLOCK_THRESHOLD = config.getInt("hosePulleyBlockThreshold", FLUIDS, 10000, -1,
            1_000_000, "[in Blocks] A body this large is an endless source. -1 to disable.");
        FILL_INFINITE = config.getBoolean("fillInfinite", FLUIDS, false,
            "Whether hose pulleys should continue filling up above-threshold sources.");
        BOTTOMLESS_FLUIDS = config.getStringList("bottomlessFluids", FLUIDS,
            new String[] {"water", "lava"}, "Fluids a large enough body of which never runs out.");
        FILL_PLACES_SOURCES = config.getBoolean("fluidFillPlaceFluidSourceBlocks", FLUIDS, true,
            "Whether hose pulleys should be allowed to place fluid sources.");
        PIPES_PLACE_FLUID_SOURCE_BLOCKS = config.getBoolean("pipesPlaceFluidSourceBlocks", FLUIDS,
            true, "Whether open-ended pipes should be allowed to place fluid sources.");
    }
}

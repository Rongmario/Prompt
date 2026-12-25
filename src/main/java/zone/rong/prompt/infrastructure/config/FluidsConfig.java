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
    }
}

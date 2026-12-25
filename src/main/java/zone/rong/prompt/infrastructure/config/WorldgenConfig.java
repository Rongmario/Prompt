/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The world generation settings. Copper is there because 1.12.2 has none of its own. */
public final class WorldgenConfig {

    private static final String WORLDGEN = "worldgen";

    public static boolean DISABLE_WORLD_GEN;
    public static int COPPER_VEINS_PER_CHUNK;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private WorldgenConfig() {}

    static void load(Configuration config) {
        DISABLE_WORLD_GEN = config.getBoolean("disableWorldGen", WORLDGEN, false,
            "Prevents all worldgen added by Prompt from taking effect.");
        COPPER_VEINS_PER_CHUNK = config.getInt("copperVeinsPerChunk", WORLDGEN, 6, 0, 64,
            "How many veins of copper ore a chunk gets. Set it to 0 when another mod generates copper.");
    }
}

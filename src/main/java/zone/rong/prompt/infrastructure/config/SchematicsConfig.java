/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The schematic settings, with Create's names, defaults and ranges. */
public final class SchematicsConfig {

    private static final String SCHEMATICS = "schematics";

    public static int MAX_SCHEMATICS;
    /** In kilobytes. */
    public static int MAX_TOTAL_SCHEMATIC_SIZE;

    /** Ticks between two shots of a schematicannon. */
    public static int SCHEMATICANNON_DELAY;
    public static int SHOTS_PER_GUNPOWDER;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private SchematicsConfig() {}

    static void load(Configuration config) {
        MAX_SCHEMATICS = config.getInt("maxSchematics", SCHEMATICS, 10, 1, Integer.MAX_VALUE,
            "The amount of Schematics a player can upload until previous ones are overwritten.");
        MAX_TOTAL_SCHEMATIC_SIZE = config.getInt("maxTotalSchematicSize", SCHEMATICS, 256, 16, Integer.MAX_VALUE,
            "The maximum allowed file size of uploaded Schematics, in KiloBytes.");
        SCHEMATICANNON_DELAY = config.getInt("schematicannonDelay", SCHEMATICS, 10, 1, Integer.MAX_VALUE,
            "The delay between Block placements of a Schematicannon, in ticks.");
        SHOTS_PER_GUNPOWDER = config.getInt("schematicannonShotsPerGunpowder", SCHEMATICS, 400, 1, Integer.MAX_VALUE,
            "The amount of Blocks a Schematicannon can place with one Gunpowder.");
    }
}

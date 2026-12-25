/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The equipment settings, with Create's names, defaults and ranges. */
public final class EquipmentConfig {

    private static final String EQUIPMENT = "equipment";

    public static int MAX_SYMMETRY_WAND_RANGE;
    public static int TOOLBOX_RANGE;
    public static int AIR_IN_BACKTANK;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private EquipmentConfig() {}

    static void load(Configuration config) {
        MAX_SYMMETRY_WAND_RANGE = config.getInt("maxSymmetryWandRange", EQUIPMENT,
            50, 10, Integer.MAX_VALUE,
            "The Maximum Distance to an active mirror for the symmetry wand to trigger.");
        TOOLBOX_RANGE = config.getInt("toolboxRange", EQUIPMENT, 10, 1, Integer.MAX_VALUE,
            "The Maximum Distance at which a Toolbox can interact with Players' Inventories.");
        AIR_IN_BACKTANK = config.getInt("airInBacktank", EQUIPMENT, 900, 1, Integer.MAX_VALUE,
            "The Maximum volume of Air that can be stored in a backtank = Seconds of underwater "
                + "breathing.");
    }
}

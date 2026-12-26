/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The logistics settings, with Create's names, defaults and ranges. */
public final class LogisticsConfig {

    private static final String LOGISTICS = "logistics";

    public static int DEFAULT_EXTRACTION_TIMER;
    public static int PSI_TIMEOUT;
    public static int MECHANICAL_ARM_RANGE;
    public static int LINK_RANGE;
    public static int CHAIN_CONVEYOR_CAPACITY;
    public static int PACKAGE_PORT_RANGE;
    public static int DISPLAY_LINK_RANGE;
    public static int VAULT_CAPACITY;
    public static int BRASS_TUNNEL_TIMER;
    public static int FACTORY_GAUGE_TIMER;
    public static boolean SEAT_HOSTILE_MOBS;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private LogisticsConfig() {}

    static void load(Configuration config) {
        DEFAULT_EXTRACTION_TIMER = config.getInt("defaultExtractionTimer", LOGISTICS,
            8, 1, Integer.MAX_VALUE,
            "The amount of ticks a funnel waits between item transferrals, when it is not "
                + "re-activated by redstone.");
        PSI_TIMEOUT = config.getInt("psiTimeout", LOGISTICS, 60, 1, Integer.MAX_VALUE,
            "The amount of ticks a portable storage interface waits without a transfer before it "
                + "lets go.");
        MECHANICAL_ARM_RANGE = config.getInt("mechanicalArmRange", LOGISTICS, 5, 1, Integer.MAX_VALUE,
            "Maximum distance in blocks a Mechanical Arm can reach across.");
        CHAIN_CONVEYOR_CAPACITY = config.getInt("chainConveyorCapacity", LOGISTICS, 20, 1,
            Integer.MAX_VALUE, "The amount of packages a chain conveyor can carry at a time.");
        PACKAGE_PORT_RANGE = config.getInt("packagePortRange", LOGISTICS, 5, 1, Integer.MAX_VALUE,
            "Maximum distance in blocks a Package Port can be placed at from its target.");
        LINK_RANGE = config.getInt("linkRange", LOGISTICS, 256, 1, Integer.MAX_VALUE,
            "Maximum possible range in blocks of redstone link connections.");
        DISPLAY_LINK_RANGE = config.getInt("displayLinkRange", LOGISTICS, 64, 1, Integer.MAX_VALUE,
            "Maximum possible distance in blocks between display links and their target.");
        VAULT_CAPACITY = config.getInt("vaultCapacity", LOGISTICS, 20, 1, 2048,
            "The total amount of stacks a vault can hold per block in size.");
        BRASS_TUNNEL_TIMER = config.getInt("brassTunnelTimer", LOGISTICS, 10, 1, 10,
            "The amount of ticks a brass tunnel waits between distributions.");
        FACTORY_GAUGE_TIMER = config.getInt("factoryGaugeTimer", LOGISTICS, 100, 5, Integer.MAX_VALUE,
            "The amount of ticks a factory gauge waits between requests.");
        SEAT_HOSTILE_MOBS = config.getBoolean("seatHostileMobs", LOGISTICS, true,
            "Whether hostile mobs walking near a seat will start riding it.");
    }
}

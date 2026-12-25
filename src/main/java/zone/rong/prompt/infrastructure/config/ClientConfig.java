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

        OVERLAY_OFFSET_X = config.getInt("overlayOffsetX", OVERLAY,
            20, Integer.MIN_VALUE, Integer.MAX_VALUE,
            "Offset the overlay from goggle information by this many pixels on the X axis.");
        OVERLAY_OFFSET_Y = config.getInt("overlayOffsetY", OVERLAY,
            0, Integer.MIN_VALUE, Integer.MAX_VALUE,
            "Offset the overlay from goggle information by this many pixels on the Y axis.");
    }
}

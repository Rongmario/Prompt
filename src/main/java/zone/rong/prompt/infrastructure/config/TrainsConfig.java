/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import net.minecraftforge.common.config.Configuration;

/** The train settings, with Create's names, defaults and ranges. */
public final class TrainsConfig {

    private static final String TRAINS = "trains";
    private static final String TRAIN_STATS = "trains.trainStats";

    public static int MAX_ASSEMBLY_LENGTH;
    public static int MAX_BOGEY_COUNT;
    public static int MAX_TRACK_PLACEMENT_LENGTH;

    public static float TOP_SPEED;
    public static float ACCELERATION;
    public static boolean TRAINS_CAUSE_DAMAGE;
    public static float MANUAL_SPEED_MODIFIER;
    public static float TURNING_TOP_SPEED;
    public static float POWERED_TOP_SPEED;
    public static float POWERED_TURNING_TOP_SPEED;
    public static float POWERED_ACCELERATION;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private TrainsConfig() {}

    static void load(Configuration config) {
        MAX_ASSEMBLY_LENGTH = config.getInt("maxAssemblyLength", TRAINS, 128, 5, 512,
            "Maximum length of a Train Stations' assembly track.");
        MAX_BOGEY_COUNT = config.getInt("maxBogeyCount", TRAINS, 20, 1, 200,
            "Maximum amount of bogeys assembled as a single Train.");
        MAX_TRACK_PLACEMENT_LENGTH = config.getInt("maxTrackPlacementLength", TRAINS, 32, 16, 128,
            "Maximum length of track that can be placed as one batch or turn.");
        MANUAL_SPEED_MODIFIER = config.getFloat("manualTrainSpeedModifier", TRAINS, 0.75F, 0,
            Float.MAX_VALUE,
            "Relative speed of a manually controlled Train compared to a Scheduled one.");

        TOP_SPEED = config.getFloat("trainTopSpeed", TRAIN_STATS, 28.0F, 0, Float.MAX_VALUE,
            "[in Blocks/Second] The top speed of any assembled Train.");
        TURNING_TOP_SPEED = config.getFloat("trainTurningTopSpeed", TRAIN_STATS, 14.0F, 0,
            Float.MAX_VALUE, "[in Blocks/Second] The top speed of Trains during a turn.");
        POWERED_TOP_SPEED = config.getFloat("poweredTrainTopSpeed", TRAIN_STATS, 40.0F, 0,
            Float.MAX_VALUE, "[in Blocks/Second] The top speed of powered Trains.");
        POWERED_TURNING_TOP_SPEED = config.getFloat("poweredTrainTurningTopSpeed", TRAIN_STATS,
            20.0F, 0, Float.MAX_VALUE,
            "[in Blocks/Second] The top speed of powered Trains during a turn.");
        POWERED_ACCELERATION = config.getFloat("poweredTrainAcceleration", TRAIN_STATS, 3.0F, 0,
            Float.MAX_VALUE, "[in Blocks/Second squared] The acceleration of powered Trains.");
        TRAINS_CAUSE_DAMAGE = config.getBoolean("trainsCauseDamage", TRAIN_STATS, true,
            "Whether trains hurt whatever they run into.");
        ACCELERATION = config.getFloat("trainAcceleration", TRAIN_STATS, 3.0F, 0, Float.MAX_VALUE,
            "[in Blocks/Second squared] The acceleration of any assembled Train.");
    }
}

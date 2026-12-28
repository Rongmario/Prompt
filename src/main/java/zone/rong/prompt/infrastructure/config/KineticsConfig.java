/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import java.util.Arrays;
import zone.rong.prompt.api.contraption.ContraptionMovementSetting;
import net.minecraftforge.common.config.Configuration;

/** The kinetics settings, with Create's names, defaults and ranges. */
public final class KineticsConfig {

    private static final String KINETICS = "kinetics";
    private static final String FAN = "kinetics.encasedFan";
    private static final String CONTRAPTIONS = "kinetics.contraptions";
    private static final String STATS = "kinetics.stats";

    public static boolean DISABLE_STRESS;
    public static int MAX_BELT_LENGTH;
    public static int MAX_CHAIN_CONVEYOR_LENGTH;
    public static int MAX_CHAIN_CONVEYOR_CONNECTIONS;
    public static int CRUSHING_DAMAGE;
    public static float MAX_ROTATION_SPEED;
    public static int VALIDATION_FREQUENCY;
    public static float CRANK_HUNGER_MULTIPLIER;
    public static int MINIMUM_WINDMILL_SAILS;
    public static int WINDMILL_SAILS_PER_RPM;
    public static int MAX_EJECTOR_DISTANCE;

    public static int FAN_PUSH_DISTANCE;
    public static int FAN_PULL_DISTANCE;
    public static int FAN_BLOCK_CHECK_RATE;
    public static int FAN_ROTATION_ARGMAX;
    public static int FAN_PROCESSING_TIME;

    public static int MAX_BLOCKS_MOVED;
    public static int MAX_CHASSIS_RANGE;
    public static int MAX_PISTON_POLES;
    public static int MAX_ROPE_LENGTH;
    public static int TICKRATE_SYNC_TIMER;
    public static int ROLLER_FILL_DEPTH;
    public static int MAX_CART_COUPLING_LENGTH;
    public static boolean SURVIVAL_CONTRAPTION_PICKUP;
    public static boolean MOVE_ITEMS_TO_STORAGE;
    public static boolean HARVEST_PARTIALLY_GROWN;
    public static boolean HARVESTER_REPLANTS;
    public static boolean NO_DROP_WHEN_CONTRAPTION_REPLACE_BLOCKS;

    public static ContraptionMovementSetting SPAWNER_MOVEMENT;
    public static ContraptionMovementSetting OBSIDIAN_MOVEMENT;

    public static float MEDIUM_SPEED;
    public static float FAST_SPEED;

    // An empty configuration answers with the defaults.
    static {
        load(new Configuration());
    }

    private KineticsConfig() {}

    static void load(Configuration config) {
        DISABLE_STRESS = config.getBoolean("disableStress", KINETICS, false,
            "Disable the Stress mechanic altogether.");
        MAX_BELT_LENGTH = config.getInt("maxBeltLength", KINETICS, 20, 5, Integer.MAX_VALUE,
            "Maximum length in blocks of mechanical belts.");
        MAX_CHAIN_CONVEYOR_CONNECTIONS = config.getInt("maxChainConveyorConnections", KINETICS,
            4, 1, Integer.MAX_VALUE,
            "Maximum amount of chain conveyor connections per wheel.");
        MAX_CHAIN_CONVEYOR_LENGTH = config.getInt("maxChainConveyorLength", KINETICS,
            32, 5, Integer.MAX_VALUE,
            "Maximum length in blocks of chain conveyor connections.");
        CRUSHING_DAMAGE = config.getInt("crushingDamage", KINETICS, 4, 0, Integer.MAX_VALUE,
            "Damage dealt by active Crushing Wheels.");
        MAX_ROTATION_SPEED = config.getInt("maxRotationSpeed", KINETICS, 256, 64, Integer.MAX_VALUE,
            "[in Revolutions per Minute] Maximum allowed rotation speed for any Kinetic Block.");
        VALIDATION_FREQUENCY = config.getInt("kineticValidationFrequency", KINETICS,
            60, 5, Integer.MAX_VALUE,
            "Game ticks between Kinetic Blocks checking whether their source is still valid.");
        CRANK_HUNGER_MULTIPLIER = config.getFloat("crankHungerMultiplier", KINETICS, 0.01F, 0, 1,
            "Multiplier used for calculating exhaustion from speed when a crank is turned.");
        MINIMUM_WINDMILL_SAILS = config.getInt("minimumWindmillSails", KINETICS,
            8, 0, Integer.MAX_VALUE,
            "Amount of sail-type blocks required for a windmill to assemble successfully.");
        WINDMILL_SAILS_PER_RPM = config.getInt("windmillSailsPerRPM", KINETICS, 8, 1, Integer.MAX_VALUE,
            "Number of sail-type blocks required to increase windmill speed by 1RPM.");
        MAX_EJECTOR_DISTANCE = config.getInt("maxEjectorDistance", KINETICS, 32, 0, Integer.MAX_VALUE,
            "Max Distance in blocks a Weighted Ejector can throw.");

        FAN_PUSH_DISTANCE = config.getInt("fanPushDistance", FAN, 20, 5, Integer.MAX_VALUE,
            "Maximum distance in blocks Fans can push entities.");
        FAN_PULL_DISTANCE = config.getInt("fanPullDistance", FAN, 20, 5, Integer.MAX_VALUE,
            "Maximum distance in blocks from where Fans can pull entities.");
        FAN_BLOCK_CHECK_RATE = config.getInt("fanBlockCheckRate", FAN, 30, 10, Integer.MAX_VALUE,
            "Game ticks between Fans checking for anything blocking their air flow.");
        FAN_ROTATION_ARGMAX = config.getInt("fanRotationArgmax", FAN, 256, 64, Integer.MAX_VALUE,
            "[in Revolutions per Minute] Rotation speed at which the maximum stats of fans are reached.");
        FAN_PROCESSING_TIME = config.getInt("fanProcessingTime", FAN, 150, 0, Integer.MAX_VALUE,
            "Game ticks required for a Fan-based processing recipe to take effect.");

        MAX_BLOCKS_MOVED = config.getInt("maxBlocksMoved", CONTRAPTIONS, 2048, 1, Integer.MAX_VALUE,
            "Maximum amount of blocks in a structure movable by Pistons, Bearings or other means.");
        TICKRATE_SYNC_TIMER = config.getInt("tickrateSyncTimer", CONTRAPTIONS, 20, 5, Integer.MAX_VALUE,
            "Ticks between the signals that tell clients how fast the server is running.");
        MAX_CHASSIS_RANGE = config.getInt("maxChassisRange", CONTRAPTIONS, 16, 1, Integer.MAX_VALUE,
            "Maximum value of a chassis attachment range.");
        MAX_PISTON_POLES = config.getInt("maxPistonPoles", CONTRAPTIONS, 64, 1, Integer.MAX_VALUE,
            "Maximum amount of extension poles behind a Mechanical Piston.");
        MAX_ROPE_LENGTH = config.getInt("maxRopeLength", CONTRAPTIONS, 384, 1, Integer.MAX_VALUE,
            "Max length of rope available off a Rope Pulley.");
        ROLLER_FILL_DEPTH = config.getInt("rollerFillDepth", CONTRAPTIONS, 12, 1, Integer.MAX_VALUE,
            "Max depth of blocks filled in using a Mechanical Roller.");
        MAX_CART_COUPLING_LENGTH = config.getInt("maxCartCouplingLength", CONTRAPTIONS,
            32, 1, Integer.MAX_VALUE,
            "Maximum allowed distance of two coupled minecarts.");
        SURVIVAL_CONTRAPTION_PICKUP = config.getBoolean("survivalContraptionPickup", CONTRAPTIONS, true,
            "Whether minecart contraptions can be picked up in survival mode.");
        MOVE_ITEMS_TO_STORAGE = config.getBoolean("moveItemsToStorage", CONTRAPTIONS, true,
            "Whether items mined or harvested by contraptions should be placed in their mounted storage.");
        HARVEST_PARTIALLY_GROWN = config.getBoolean("harvestPartiallyGrown", CONTRAPTIONS, false,
            "Whether harvesters should break crops that aren't fully grown.");
        HARVESTER_REPLANTS = config.getBoolean("harvesterReplants", CONTRAPTIONS, true,
            "Whether harvesters should replant crops after harvesting.");
        NO_DROP_WHEN_CONTRAPTION_REPLACE_BLOCKS = config.getBoolean("noDropWhenContraptionReplaceBlocks",
            CONTRAPTIONS, false,
            "Whether to prevent block dropping when contraption is placed inside in-world blocks.");

        SPAWNER_MOVEMENT = movement(config, "movableSpawners", ContraptionMovementSetting.NO_PICKUP,
            "Whether contraptions can move mob spawners.");
        OBSIDIAN_MOVEMENT = movement(config, "movableObsidian", ContraptionMovementSetting.UNMOVABLE,
            "Whether contraptions can move obsidian.");

        MEDIUM_SPEED = config.getFloat("mediumSpeed", STATS, 30.0F, 0, 4096,
            "[in Revolutions per Minute] Minimum speed of rotation to be considered 'medium'.");
        FAST_SPEED = config.getFloat("fastSpeed", STATS, 100.0F, 0, 65535,
            "[in Revolutions per Minute] Minimum speed of rotation to be considered 'fast'.");
    }

    private static ContraptionMovementSetting movement(Configuration config, String name,
                                                       ContraptionMovementSetting fallback,
                                                       String comment) {
        String chosen = config.getString(name, CONTRAPTIONS, fallback.name(), comment,
            Arrays.stream(ContraptionMovementSetting.values()).map(Enum::name).toArray(String[]::new));
        return Arrays.stream(ContraptionMovementSetting.values())
            .filter(setting -> setting.name().equalsIgnoreCase(chosen))
            .findFirst()
            .orElse(fallback);
    }
}

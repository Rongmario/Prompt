/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.infrastructure.config;

/**
 * The kinetics numbers, with Create's own defaults.
 *
 * <p>Plain constants for now. Create reads these from its server config, which Prompt has no
 * equivalent of yet.
 */
public final class KineticsConfig {

    /** A network faster than this breaks itself. */
    public static final float MAX_ROTATION_SPEED = 256.0F;

    public static final float MEDIUM_SPEED = 32.0F;

    public static final float FAST_SPEED = 128.0F;

    /** How often a block entity rechecks that its source still exists, in ticks. */
    public static final int VALIDATION_FREQUENCY = 60;

    public static final boolean DISABLE_STRESS = false;

    /** How many poles a mechanical piston may push, and so how far it can travel. */
    public static final int MAX_PISTON_POLES = 64;

    /** How far a rope pulley may lower its platform. */
    public static final int MAX_ROPE_LENGTH = 256;

    /** How far apart two carts may be and still be coupled. */
    public static final int MAX_CART_COUPLING_LENGTH = 100;

    /** A windmill below this many sails refuses to assemble. */
    public static final int MINIMUM_WINDMILL_SAILS = 8;

    /** Sails per RPM of generated speed, before the windmill's own cap. */
    public static final int WINDMILL_SAILS_PER_RPM = 8;

    private KineticsConfig() {}
}

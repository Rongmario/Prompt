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

    private KineticsConfig() {}
}

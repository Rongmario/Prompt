/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.infrastructure.config;

/**
 * The train numbers, with Create's own defaults.
 *
 * <p>Plain constants for now, like {@link KineticsConfig}. Create reads these from its server
 * config, which Prompt has no equivalent of yet.
 */
public final class TrainsConfig {

    /** Blocks per second on a straight. */
    public static final float TOP_SPEED = 28.0F;

    public static final float ACCELERATION = 3.0F;

    /** How long a train may be, which also bounds how far a collision is looked for. */
    public static final int MAX_ASSEMBLY_LENGTH = 128;

    /** The most bogeys one train may be built from. */
    public static final int MAX_BOGEY_COUNT = 20;

    private TrainsConfig() {}
}

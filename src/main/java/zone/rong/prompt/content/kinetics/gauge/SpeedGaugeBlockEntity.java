/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.gauge;

import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The speedometer. Its dial reads the rotation speed against the fastest a shaft runs at.
 */
public class SpeedGaugeBlockEntity extends GaugeBlockEntity {

    /** Create's own ceiling for rotation, which is where the dial reads full. */
    public static final float MAX_SPEED = 256.0F;

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        float speed = Math.abs(this.getSpeed());
        this.dialTarget = Math.min(1.0F, speed / MAX_SPEED);
        this.colour = colourFor(speed);
        this.sendData();
        this.markDirty();
    }

    /** White, green, yellow then red as the shaft runs faster, matching Create's tiers. */
    private static int colourFor(float speed) {
        if (speed == 0) {
            return 0xFFFFFF;
        }
        if (speed < KineticsConfig.MEDIUM_SPEED) {
            return 0x7FFF7F;
        }
        if (speed < KineticsConfig.FAST_SPEED) {
            return 0xFFE75F;
        }
        return 0xFF5F5F;
    }
}

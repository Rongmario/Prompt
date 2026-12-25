/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import java.util.Locale;

/**
 * What one step of a sequence does.
 *
 * <p>Create carries the GUI background and the translation keys here too. Prompt ships no screen
 * and no lang file, so only the numbers survive.
 */
public enum SequencerInstructions {

    TURN_ANGLE(true, true, 360, 45, 90),
    TURN_DISTANCE(true, true, 128, 5, 5),
    DELAY(true, false, 600, 20, 10),
    AWAIT(false, false, -1, -1, -1),
    END(false, false, -1, -1, -1);

    public final boolean hasValueParameter;
    public final boolean hasSpeedParameter;
    public final int maxValue;
    public final int shiftStep;
    public final int defaultValue;

    SequencerInstructions(boolean hasValueParameter, boolean hasSpeedParameter, int maxValue,
                          int shiftStep, int defaultValue) {
        this.hasValueParameter = hasValueParameter;
        this.hasSpeedParameter = hasSpeedParameter;
        this.maxValue = maxValue;
        this.shiftStep = shiftStep;
        this.defaultValue = defaultValue;
    }

    /**
     * Whether downstream components need to know how far this step is meant to travel. Only the
     * two turning instructions do, which is what a contraption actor reads to stop itself.
     */
    public boolean needsPropagation() {
        return this == TURN_ANGLE || this == TURN_DISTANCE;
    }

    public String translationKey() {
        return "gui.sequenced_gearshift.instruction." + this.name().toLowerCase(Locale.ROOT);
    }
}

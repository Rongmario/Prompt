/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

/**
 * How a turning step drives its output relative to the incoming rotation.
 */
public enum InstructionSpeedModifiers {

    FORWARD_FAST(2), FORWARD(1), BACK(-1), BACK_FAST(-2);

    public final int value;

    InstructionSpeedModifiers(int value) {
        this.value = value;
    }

    public static InstructionSpeedModifiers getByModifier(int modifier) {
        for (InstructionSpeedModifiers candidate : values()) {
            if (candidate.value == modifier) {
                return candidate;
            }
        }
        return FORWARD;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;

/**
 * How far a sequence step means to travel, expressed per unit of speed so a component turning at a
 * different ratio can scale it back.
 *
 * <p>Upstream this rides along the network and a contraption actor reads it to stop itself after
 * the right angle or distance. Prompt has no actors yet, so the gearshift records its own and
 * nothing downstream asks. See {@code docs/divergences.md}.
 */
public record SequenceContext(SequencerInstructions instruction, double relativeValue) {

    public static @Nullable SequenceContext fromGearshift(SequencerInstructions instruction,
                                                          double kineticSpeed, int absoluteValue) {
        if (!instruction.needsPropagation()) {
            return null;
        }
        return new SequenceContext(instruction, kineticSpeed == 0 ? 0 : absoluteValue / kineticSpeed);
    }

    public double getEffectiveValue(double speedAtTarget) {
        return Math.abs(this.relativeValue * speedAtTarget);
    }

    public NBTTagCompound serialize() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Mode", this.instruction.name());
        tag.setDouble("Value", this.relativeValue);
        return tag;
    }

    public static @Nullable SequenceContext deserialize(NBTTagCompound tag) {
        if (tag.isEmpty()) {
            return null;
        }
        String mode = tag.getString("Mode");
        for (SequencerInstructions instruction : SequencerInstructions.values()) {
            if (instruction.name().equals(mode)) {
                return new SequenceContext(instruction, tag.getDouble("Value"));
            }
        }
        return null;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * One step of a sequence: what to do, how fast, and for how much.
 */
public class Instruction {

    public SequencerInstructions instruction;
    public InstructionSpeedModifiers speedModifier;
    public int value;

    public Instruction(SequencerInstructions instruction) {
        this(instruction, 1);
    }

    public Instruction(SequencerInstructions instruction, int value) {
        this(instruction, InstructionSpeedModifiers.FORWARD, value);
    }

    public Instruction(SequencerInstructions instruction, InstructionSpeedModifiers speedModifier,
                       int value) {
        this.instruction = instruction;
        this.speedModifier = speedModifier;
        this.value = value;
    }

    /**
     * How many ticks this step takes at the given speed. Turning overshoots by two ticks on
     * purpose, because the progress check stops the step early once the target is reached.
     */
    public int getDuration(float currentProgress, float speed) {
        float stepSpeed = Math.abs(speed * this.speedModifier.value);
        double target = this.value - currentProgress;

        return switch (this.instruction) {
            case TURN_ANGLE -> (int) Math.ceil(target / KineticBlockEntity.convertToAngular(stepSpeed)) + 2;
            case TURN_DISTANCE -> (int) Math.ceil(target / KineticBlockEntity.convertToLinear(stepSpeed)) + 2;
            case DELAY -> (int) target;
            case AWAIT -> -1;
            case END -> 0;
        };
    }

    /**
     * How much of the step's target one tick covers.
     */
    public float getTickProgress(float speed) {
        return switch (this.instruction) {
            case TURN_ANGLE -> KineticBlockEntity.convertToAngular(speed);
            case TURN_DISTANCE -> KineticBlockEntity.convertToLinear(speed);
            case DELAY -> 1;
            case AWAIT, END -> 0;
        };
    }

    /**
     * What the output turns at while this step runs. The timing instructions stop it.
     */
    public int getSpeedModifier() {
        return switch (this.instruction) {
            case TURN_ANGLE, TURN_DISTANCE -> this.speedModifier.value;
            case DELAY, AWAIT, END -> 0;
        };
    }

    public OnIsPoweredResult onRedstonePulse() {
        return this.instruction == SequencerInstructions.AWAIT
            ? OnIsPoweredResult.CONTINUE : OnIsPoweredResult.NOTHING;
    }

    public static NBTTagList serializeAll(List<Instruction> instructions) {
        NBTTagList list = new NBTTagList();
        instructions.forEach(instruction -> list.appendTag(instruction.serialize()));
        return list;
    }

    public static List<Instruction> deserializeAll(NBTTagList list) {
        if (list.isEmpty()) {
            return createDefault();
        }
        List<Instruction> instructions = new ArrayList<>(5);
        for (int index = 0; index < list.tagCount(); index++) {
            instructions.add(deserialize(list.getCompoundTagAt(index)));
        }
        return instructions;
    }

    /**
     * Create's own default program: a quarter turn, then stop.
     */
    public static List<Instruction> createDefault() {
        List<Instruction> instructions = new ArrayList<>(5);
        instructions.add(new Instruction(SequencerInstructions.TURN_ANGLE, 90));
        instructions.add(new Instruction(SequencerInstructions.END));
        return instructions;
    }

    public NBTTagCompound serialize() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Type", this.instruction.name());
        tag.setString("Modifier", this.speedModifier.name());
        tag.setInteger("Value", this.value);
        return tag;
    }

    public static Instruction deserialize(NBTTagCompound tag) {
        return new Instruction(
            readEnum(tag.getString("Type"), SequencerInstructions.values(), SequencerInstructions.END),
            readEnum(tag.getString("Modifier"), InstructionSpeedModifiers.values(),
                InstructionSpeedModifiers.FORWARD),
            tag.getInteger("Value"));
    }

    private static <E extends Enum<E>> E readEnum(String name, E[] values, E fallback) {
        for (E value : values) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return fallback;
    }
}

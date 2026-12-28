/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.kinetics.transmission.SplitShaftBlockEntity;

/**
 * Runs a short program against its output shaft. Each step either turns the output for a set angle
 * or distance, waits a while, or waits for a redstone pulse.
 */
public class SequencedGearshiftBlockEntity extends SplitShaftBlockEntity {

    /** Create's screen holds five steps, and the block state's progress light counts to five. */
    public static final int MAX_INSTRUCTIONS = 5;

    private List<Instruction> instructions = Instruction.createDefault();

    private int currentInstruction = -1;
    private int currentInstructionDuration = -1;
    private float currentInstructionProgress;
    private int timer;
    private boolean poweredPreviously;

    /** The progress light. It stays on after the last step for as long as the power does. */
    private int displayState;

    public boolean isIdle() {
        return this.currentInstruction == -1;
    }

    public int getDisplayState() {
        return this.displayState;
    }

    public List<Instruction> getInstructions() {
        return this.instructions;
    }

    public @Nullable SequenceContext getSequenceContext() {
        return this.sequenceContext;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.isIdle() || this.world.isRemote || this.currentInstructionDuration < 0) {
            return;
        }
        if (this.timer < this.currentInstructionDuration) {
            this.timer++;
            this.currentInstructionProgress +=
                this.getInstruction(this.currentInstruction).getTickProgress(this.getSpeed());
            return;
        }
        this.run(this.currentInstruction + 1);
    }

    /**
     * A speed change rescales what is left of the current step, so a sequence stays the right
     * length when the network speeds up halfway through.
     */
    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);

        if (this.isIdle() || Math.abs(previousSpeed) == Math.abs(this.getSpeed())) {
            return;
        }
        Instruction instruction = this.getInstruction(this.currentInstruction);
        if (instruction == null) {
            return;
        }
        if (this.getSpeed() == 0) {
            this.run(-1);
            return;
        }
        this.currentInstructionDuration =
            instruction.getDuration(this.currentInstructionProgress, this.getTheoreticalSpeed());
        this.timer = 0;
    }

    public void onRedstoneUpdate(boolean isPowered, boolean wasRunning) {
        if (this.computer.isAttached()) {
            return;
        }
        if (!this.poweredPreviously && isPowered) {
            this.risingFlank();
        }
        this.poweredPreviously = isPowered;

        if (!this.isIdle() || isPowered == wasRunning) {
            return;
        }
        if (!this.world.isBlockPowered(this.pos)) {
            this.setDisplayState(0);
            return;
        }
        if (this.getSpeed() != 0) {
            this.run(0);
        }
    }

    /**
     * An AWAIT step blocks until a pulse arrives, which is how a sequence waits on something
     * outside itself.
     */
    public void risingFlank() {
        Instruction instruction = this.getInstruction(this.currentInstruction);
        if (instruction == null) {
            return;
        }
        if (instruction.onRedstonePulse() == OnIsPoweredResult.CONTINUE) {
            this.run(this.currentInstruction + 1);
        }
    }

    /**
     * Starts a step, or stops the sequence when the index runs past END. The output's ratio has
     * changed either way, so the component leaves the network and joins it again next tick.
     */
    public void run(int instructionIndex) {
        Instruction instruction = this.getInstruction(instructionIndex);

        if (instruction == null || instruction.instruction == SequencerInstructions.END) {
            if (this.getModifier() != 0) {
                this.reattachNextTick();
            }
            this.currentInstruction = -1;
            this.currentInstructionDuration = -1;
            this.currentInstructionProgress = 0;
            this.sequenceContext = null;
            this.timer = 0;
            this.setDisplayState(this.world.isBlockPowered(this.pos) ? this.displayState : 0);
            return;
        }

        this.reattachNextTick();
        this.currentInstruction = instructionIndex;
        this.currentInstructionDuration = instruction.getDuration(0, this.getTheoreticalSpeed());
        this.currentInstructionProgress = 0;
        this.sequenceContext = SequenceContext.fromGearshift(instruction.instruction,
            this.getTheoreticalSpeed() * this.getModifier(), instruction.value);
        this.timer = 0;
        this.setDisplayState(Math.min(instructionIndex + 1, MAX_INSTRUCTIONS));
    }

    /** Replaces the program, stopping whatever is running. */
    public void setInstructions(List<Instruction> program) {
        this.run(-1);
        this.instructions = program.isEmpty() ? Instruction.createDefault() : program;
        this.notifyUpdate();
    }

    private void reattachNextTick() {
        this.detachKinetics();
        this.updateSpeed = true;
    }

    /** A sequence keeps its own context, whatever drives it. */
    @Override
    protected void copySequenceContextFrom(KineticBlockEntity source) {}

    /**
     * The progress light lives on the block entity, so the chunk has to be re-baked and the
     * comparator told by hand. Create gets both for free from its block state change.
     */
    private void setDisplayState(int state) {
        this.displayState = state;
        this.notifyUpdate();
        if (this.world != null && !this.world.isRemote) {
            this.world.updateComparatorOutputLevel(this.pos, this.getBlockState().getBlock());
        }
    }

    public @Nullable Instruction getInstruction(int instructionIndex) {
        return instructionIndex >= 0 && instructionIndex < this.instructions.size()
            ? this.instructions.get(instructionIndex) : null;
    }

    @Override
    public float getRotationSpeedModifier(EnumFacing face) {
        return !this.hasSource() || face == this.getSourceFacing() ? 1 : this.getModifier();
    }

    /**
     * Zero while idle, which is what stops the output between steps.
     */
    public int getModifier() {
        if (this.isIdle() || this.currentInstruction >= this.instructions.size()) {
            return 0;
        }
        return this.instructions.get(this.currentInstruction).getSpeedModifier();
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.currentInstruction = tag.getInteger("InstructionIndex");
        this.currentInstructionDuration = tag.getInteger("InstructionDuration");
        this.currentInstructionProgress = tag.getFloat("InstructionProgress");
        this.poweredPreviously = tag.getBoolean("PrevPowered");
        this.timer = tag.getInteger("Timer");
        this.instructions = Instruction.deserializeAll(tag.getTagList("Instructions", 10));
        this.displayState = tag.getInteger("DisplayState");
        super.read(tag, clientPacket);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("InstructionIndex", this.currentInstruction);
        tag.setInteger("InstructionDuration", this.currentInstructionDuration);
        tag.setFloat("InstructionProgress", this.currentInstructionProgress);
        tag.setInteger("Timer", this.timer);
        tag.setBoolean("PrevPowered", this.poweredPreviously);
        tag.setTag("Instructions", Instruction.serializeAll(this.instructions));
        tag.setInteger("DisplayState", this.displayState);
        return super.write(tag, clientPacket);
    }
}

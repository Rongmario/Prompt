/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.piston;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;
import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.IControlContraption;
import zone.rong.prompt.content.contraptions.MovementMode;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A mover that slides its structure along one line: the mechanical piston and the rope pulley.
 *
 * <p>{@link #offset} is how far along that line the structure currently is, in blocks, and the
 * single source of truth. The entity's position is recomputed from it rather than integrated, so a
 * dropped packet shows up as a jump rather than as drift.
 *
 * <p>Each step of travel is gated on {@link ContraptionCollider}, so running the structure into a
 * block stops it where it is and disassembles it if the mode allows.
 */
public abstract class LinearActuatorBlockEntity extends KineticBlockEntity
    implements IControlContraption, IDisplayAssemblyExceptions {

    public float offset;
    public boolean running;
    public boolean assembleNextTick;
    public boolean needsContraption = true;

    protected @Nullable AbstractContraptionEntity movedContraption;
    protected boolean forceMove = true;
    protected boolean waitingForSpeedChange;
    protected boolean removed;
    protected @Nullable AssemblyException lastException;
    protected ScrollOptionBehaviour<MovementMode> movementMode;

    /** How far the server says the offset has moved since the client last heard, spread over ticks. */
    protected float clientOffsetDiff;

    /** Blocks a sequenced drive still allows, or negative when nothing limits it. */
    private double sequencedOffsetLimit = -1;

    protected LinearActuatorBlockEntity() {
        this.setLazyTickRate(3);
    }

    public abstract void disassemble();

    protected abstract void assemble() throws AssemblyException;

    protected abstract int getExtensionRange();

    protected abstract int getInitialOffset();

    protected abstract Vec3d toMotionVector(float speed);

    protected abstract Vec3d toPosition(float offset);

    /** Run on each whole block of travel, which is where the pulley looks for a new platform. */
    protected void visitNewPosition() {}

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CONTRAPTION_ACTORS);
        behaviours.add(this.movementMode = new ScrollOptionBehaviour<>(MovementMode.class,
            "prompt.contraptions.movement_mode", this, this.getMovementModeSlot()));
        this.movementMode.withCallback(value -> this.waitingForSpeedChange = false);
    }

    protected abstract ValueBoxTransform getMovementModeSlot();

    @Override
    public @Nullable AssemblyException getLastAssemblyException() {
        return this.lastException;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.movedContraption != null && !this.movedContraption.isEntityAlive()) {
            this.movedContraption = null;
        }
        if (this.isPassive()) {
            return;
        }

        if (this.world.isRemote) {
            this.clientOffsetDiff *= 0.75F;
        }

        if (this.waitingForSpeedChange) {
            this.holdStill();
            return;
        }

        if (!this.world.isRemote && this.assembleNextTick) {
            this.assembleNextTick = false;
            this.runAssemblyTick();
            return;
        }

        if (!this.running) {
            return;
        }

        boolean present = this.movedContraption != null;
        if (this.needsContraption && !present) {
            return;
        }

        float movementSpeed = this.getMovementSpeed();
        if (this.sequencedOffsetLimit >= 0) {
            movementSpeed = (float) MathHelper.clamp(movementSpeed, -this.sequencedOffsetLimit,
                this.sequencedOffsetLimit);
        }
        float newOffset = this.offset + movementSpeed;
        if ((int) newOffset != (int) this.offset) {
            this.visitNewPosition();
        }

        if (present && this.moveContraption()) {
            // A fast structure can be most of a block short of what it ran into.
            this.movedContraption.setContraptionMotion(Vec3d.ZERO);
            this.offset = this.getGridOffset(this.offset);
            this.resetContraptionToOffset();
            this.collided();
            return;
        }
        if (!present || !this.movedContraption.isStalled()) {
            this.offset = newOffset;
            if (this.sequencedOffsetLimit >= 0) {
                this.sequencedOffsetLimit =
                    Math.max(0, this.sequencedOffsetLimit - Math.abs(movementSpeed));
            }
        }

        int extensionRange = this.getExtensionRange();
        if (this.offset > 0 && this.offset < extensionRange) {
            return;
        }

        this.offset = this.offset <= 0 ? 0 : extensionRange;
        if (this.world.isRemote) {
            return;
        }
        this.resetContraptionToOffset();
        this.tryDisassemble();
        if (this.waitingForSpeedChange) {
            this.forceMove = true;
            this.sendData();
        }
    }

    /**
     * Held at the end of its travel by a movement mode that refuses to put the structure back. The
     * client still has to close the gap to wherever the server says the offset is.
     */
    private void holdStill() {
        if (this.movedContraption == null) {
            return;
        }
        if (this.world.isRemote) {
            float syncSpeed = this.clientOffsetDiff / 2.0F;
            this.offset += syncSpeed;
            this.movedContraption.setContraptionMotion(this.toMotionVector(syncSpeed));
            return;
        }
        this.movedContraption.setContraptionMotion(Vec3d.ZERO);
    }

    private void runAssemblyTick() {
        if (this.running) {
            if (this.getSpeed() == 0) {
                this.tryDisassemble();
            } else {
                this.sendData();
            }
            return;
        }
        if (this.getSpeed() != 0) {
            try {
                this.assemble();
                this.lastException = null;
            } catch (AssemblyException e) {
                this.lastException = e;
            }
        }
        this.sendData();
    }

    protected boolean isPassive() {
        return false;
    }

    /** The elevator is always {@code MOVE_NEVER_PLACE}, so its mode is not the cycled one. */
    protected MovementMode getMovementMode() {
        return this.movementMode.get();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.movedContraption != null && !this.world.isRemote) {
            this.sendData();
        }
    }

    protected int getGridOffset(float offset) {
        return MathHelper.clamp((int) (offset + 0.5F), 0, this.getExtensionRange());
    }

    public float getInterpolatedOffset(float partialTicks) {
        return MathHelper.clamp(this.offset + (partialTicks - 0.5F) * this.getMovementSpeed(), 0,
            this.getExtensionRange());
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.sequencedOffsetLimit = -1;
        if (this.isPassive()) {
            return;
        }

        this.assembleNextTick = true;
        this.waitingForSpeedChange = false;
        if (this.sequenceContext != null
            && this.sequenceContext.instruction() == SequencerInstructions.TURN_DISTANCE) {
            this.sequencedOffsetLimit =
                this.sequenceContext.getEffectiveValue(this.getTheoreticalSpeed());
        }

        if (this.movedContraption == null || previousSpeed == 0
            || Math.signum(previousSpeed) == Math.signum(this.getSpeed())) {
            return;
        }

        // Reversing mid-travel snaps to the nearest sixteenth, so the structure does not end up
        // between grid positions when it is eventually put back.
        if (!this.movedContraption.isStalled()) {
            this.offset = Math.round(this.offset * 16.0F) / 16.0F;
            this.resetContraptionToOffset();
        }
        if (this.movedContraption.getContraption() != null) {
            this.movedContraption.getContraption().stop(this.world);
        }
    }

    @Override
    public void remove() {
        this.removed = true;
        if (!this.world.isRemote) {
            this.disassemble();
        }
        super.remove();
    }

    protected void tryDisassemble() {
        if (this.removed) {
            this.disassemble();
            return;
        }
        if (this.getMovementMode() == MovementMode.MOVE_NEVER_PLACE) {
            this.waitingForSpeedChange = true;
            return;
        }
        if ((int) (this.offset + 0.5F) != this.getInitialOffset()
            && this.getMovementMode() == MovementMode.MOVE_PLACE_RETURNED) {
            this.waitingForSpeedChange = true;
            return;
        }
        this.disassemble();
    }

    /** Returns true when the structure ran into the world and cannot take this step. */
    protected boolean moveContraption() {
        if (this.movedContraption.isStalled()) {
            this.movedContraption.setContraptionMotion(Vec3d.ZERO);
            return false;
        }
        float speed = this.getMovementSpeed();
        if (this.sequencedOffsetLimit >= 0) {
            speed = (float) MathHelper.clamp(speed, -this.sequencedOffsetLimit,
                this.sequencedOffsetLimit);
        }
        Vec3d motion = this.toMotionVector(speed);
        this.movedContraption.setContraptionMotion(motion);
        this.movedContraption.move(motion.x, motion.y, motion.z);
        return ContraptionCollider.collideBlocks(this.movedContraption);
    }

    /**
     * The structure hit the world. The client only waits, because the server decides where travel
     * ended and sends the offset back.
     */
    protected void collided() {
        if (this.world.isRemote) {
            this.waitingForSpeedChange = true;
            return;
        }
        this.offset = this.getGridOffset(this.offset - this.getMovementSpeed());
        this.resetContraptionToOffset();
        this.tryDisassemble();
    }

    protected void resetContraptionToOffset() {
        if (this.movedContraption == null || !this.movedContraption.isEntityAlive()) {
            return;
        }
        Vec3d position = this.toPosition(this.offset);
        this.movedContraption.setPosition(position.x, position.y, position.z);
        if (this.getSpeed() == 0 || this.waitingForSpeedChange) {
            this.movedContraption.setContraptionMotion(Vec3d.ZERO);
        }
    }

    public float getMovementSpeed() {
        float speed = MathHelper.clamp(convertToLinear(this.getSpeed()), -0.49F, 0.49F);
        if (this.world.isRemote) {
            speed *= ServerSpeedProvider.get();
        }
        speed += this.clientOffsetDiff / 2.0F;
        if (this.sequencedOffsetLimit >= 0) {
            float limit = (float) this.sequencedOffsetLimit;
            speed = MathHelper.clamp(speed, -limit, limit);
        }
        return speed;
    }

    public Vec3d getMotionVector() {
        return this.toMotionVector(this.getMovementSpeed());
    }

    public @Nullable AbstractContraptionEntity getMovedContraption() {
        return this.movedContraption;
    }

    @Override
    public void onStall() {
        if (!this.world.isRemote) {
            this.forceMove = true;
            this.sendData();
        }
    }

    /** The run of poles or rope this was travelling along is gone, so the travel is void. */
    public void onLengthBroken() {
        this.offset = 0;
        this.sendData();
    }

    @Override
    public boolean isValid() {
        return !this.isInvalid();
    }

    @Override
    public void attach(ControlledContraptionEntity contraption) {
        this.movedContraption = contraption;
        if (!this.world.isRemote) {
            this.running = true;
            this.sendData();
        }
    }

    @Override
    public boolean isAttachedTo(AbstractContraptionEntity contraption) {
        return this.movedContraption == contraption;
    }

    @Override
    public BlockPos getBlockPosition() {
        return this.pos;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Running", this.running);
        tag.setBoolean("Waiting", this.waitingForSpeedChange);
        tag.setFloat("Offset", this.offset);
        tag.setDouble("SequencedOffsetLimit", this.sequencedOffsetLimit);
        if (this.lastException != null) {
            tag.setTag("LastException", this.lastException.serialize());
        }
        NBTTagCompound written = super.write(tag, clientPacket);

        if (clientPacket && this.forceMove) {
            written.setBoolean("ForceMovement", true);
            this.forceMove = false;
        }
        return written;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        boolean forceMovement = tag.hasKey("ForceMovement");
        float offsetBefore = this.offset;

        this.running = tag.getBoolean("Running");
        this.waitingForSpeedChange = tag.getBoolean("Waiting");
        this.offset = tag.getFloat("Offset");
        this.sequencedOffsetLimit =
            tag.hasKey("SequencedOffsetLimit") ? tag.getDouble("SequencedOffsetLimit") : -1;
        this.lastException = tag.hasKey("LastException")
            ? AssemblyException.deserialize(tag.getCompoundTag("LastException")) : null;
        super.read(tag, clientPacket);

        if (!clientPacket) {
            return;
        }
        if (forceMovement) {
            this.resetContraptionToOffset();
        } else if (this.running) {
            // Close the gap over the next few ticks rather than teleporting the structure.
            this.clientOffsetDiff = this.offset - offsetBefore;
            this.offset = offsetBefore;
        }
        if (!this.running) {
            this.movedContraption = null;
        }
    }
}

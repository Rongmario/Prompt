/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A bearing whose own structure drives it. Its generated speed comes from how many sails that
 * structure has, so it only has a speed at all while something is assembled.
 *
 * <p>Create picks the direction from a value box. Prompt has none, so sneaking on the block flips
 * it.
 */
public class WindmillBearingBlockEntity extends MechanicalBearingBlockEntity {

    /** Sails beyond this add nothing, which is Create's own cap. */
    private static final int MAX_GENERATED_RPM = 16;

    private ScrollOptionBehaviour<RotationDirection> direction;
    private float lastGeneratedSpeed;

    /** Set when the structure has to come apart for a reason other than the player asking. */
    private boolean queuedReassembly;

    /** A windmill picks which way it turns where other bearings pick what happens on stopping. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.WINDMILL, AllAdvancements.WINDMILL_MAXED);
        behaviours.remove(this.rotationMode);
        behaviours.add(this.direction = new ScrollOptionBehaviour<>(RotationDirection.class,
            "prompt.contraptions.windmill.rotation_direction", this,
            MoverValueBox.behind(BearingBlock.FACING, (state, side) -> true)));
        this.direction.withCallback(value -> {
            if (this.running && !this.world.isRemote) {
                this.updateGeneratedRotation();
            }
        });
    }

    @Override
    protected boolean isWindmill() {
        return true;
    }

    @Override
    public boolean isWoodenTop() {
        return true;
    }

    @Override
    public void updateGeneratedRotation() {
        super.updateGeneratedRotation();
        this.lastGeneratedSpeed = this.getGeneratedSpeed();
        this.queuedReassembly = false;
    }

    /**
     * A windmill assembles on the player's word, never because its speed changed, since its speed
     * is a consequence of being assembled.
     */
    @Override
    public void onSpeedChanged(float previousSpeed) {
        boolean queued = this.assembleNextTick;
        super.onSpeedChanged(previousSpeed);
        this.assembleNextTick = queued;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || !this.queuedReassembly) {
            return;
        }
        this.queuedReassembly = false;
        if (!this.running) {
            this.assembleNextTick = true;
        }
    }

    /** Used by a mover that has to take the windmill apart and put it straight back. */
    public void disassembleForMovement() {
        if (!this.running) {
            return;
        }
        this.disassemble();
        this.queuedReassembly = true;
    }

    @Override
    public float getGeneratedSpeed() {
        if (!this.running) {
            return 0;
        }
        if (!(this.movedContraption != null
            && this.movedContraption.getContraption() instanceof BearingContraption contraption)) {
            return this.lastGeneratedSpeed;
        }
        int sails = contraption.getSailBlocks() / KineticsConfig.WINDMILL_SAILS_PER_RPM;
        return MathHelper.clamp(sails, 1, MAX_GENERATED_RPM) * (this.direction.get() == RotationDirection.CLOCKWISE ? 1 : -1);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setFloat("LastGenerated", this.lastGeneratedSpeed);
        tag.setBoolean("QueueAssembly", this.queuedReassembly);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        if (!this.wasMoved) {
            this.lastGeneratedSpeed = tag.getFloat("LastGenerated");
        }
        this.queuedReassembly = tag.getBoolean("QueueAssembly");
        super.read(tag, clientPacket);
    }
}

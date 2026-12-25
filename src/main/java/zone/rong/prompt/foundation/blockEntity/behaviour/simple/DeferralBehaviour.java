/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.simple;

import java.util.function.BooleanSupplier;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Runs a check on the next tick, and keeps asking until it reports it is done.
 *
 * <p>This is what stops a machine searching for a recipe every tick. Something that could change
 * the answer schedules the check instead.
 */
public class DeferralBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<DeferralBehaviour> TYPE = new BehaviourType<>("Deferral");

    private final BooleanSupplier callback;

    private boolean needsUpdate;

    public DeferralBehaviour(SmartBlockEntity blockEntity, BooleanSupplier callback) {
        super(blockEntity);
        this.callback = callback;
    }

    public void scheduleUpdate() {
        this.needsUpdate = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.needsUpdate && this.callback.getAsBoolean()) {
            this.needsUpdate = false;
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("NeedsUpdate", this.needsUpdate);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.needsUpdate = tag.getBoolean("NeedsUpdate");
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}

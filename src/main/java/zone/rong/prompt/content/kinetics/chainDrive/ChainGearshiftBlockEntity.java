/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.chainDrive;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Scales the chain it drives by the redstone signal it reads, so one row can run at several speeds.
 *
 * <p>The signal is read lazily rather than on every tick, and a change tears the network down and
 * builds it again, because the ratio applies to everything the chain reaches.
 */
public class ChainGearshiftBlockEntity extends ChainDriveBlockEntity {

    private int signal;
    private boolean signalChanged;

    public ChainGearshiftBlockEntity() {
        this.setLazyTickRate(40);
    }

    public float getModifier() {
        return getModifierForSignal(this.signal);
    }

    public void neighbourChanged() {
        if (this.world == null) {
            return;
        }
        if (this.world.getRedstonePowerFromNeighbors(this.pos) != this.signal) {
            this.signalChanged = true;
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        this.neighbourChanged();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || !this.signalChanged) {
            return;
        }
        this.signalChanged = false;
        this.analogSignalChanged(this.world.getRedstonePowerFromNeighbors(this.pos));
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Signal", this.signal);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.signal = tag.getInteger("Signal");
        super.read(tag, clientPacket);
    }

    protected void analogSignalChanged(int newSignal) {
        this.detachKinetics();
        this.removeSource();
        this.signal = newSignal;
        this.attachKinetics();
    }

    /**
     * Signal 1 and 2 both give the same step, which is Create's own off-by-one and not a mistake
     * here.
     */
    protected static float getModifierForSignal(int power) {
        return power == 0 ? 1 : 1 + (power + 1) / 16.0F;
    }
}

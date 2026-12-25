/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crank;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Turns a quarter and stops. The handle's angle is driven from the click rather than from the
 * network, so it lines up with the quarter it was asked for.
 */
public class ValveHandleBlockEntity extends HandCrankBlockEntity {

    private static final int QUARTER = 90;

    /** Clicks within this many ticks of the last one are ignored. */
    public int cooldown;

    protected int startAngle;
    protected int targetAngle;
    protected int totalUseTicks;

    @Override
    public void tick() {
        super.tick();
        if (this.inUse == 0 && this.cooldown > 0) {
            this.cooldown--;
        }
        this.independentAngle = this.world.isRemote ? this.getIndependentAngle(0) : 0;
    }

    @Override
    public float getIndependentAngle(float partialTicks) {
        // Driven by someone else, so it follows the network like any other kinetic model.
        if (this.inUse == 0 && this.hasSource() && this.getSpeed() != 0) {
            return (float) (AnimationTickHolder.getRenderTime(partialTicks) * this.getSpeed()
                * 3.0D / 10.0D % 360.0D);
        }

        int step = this.getBlockState().getValue(ValveHandleBlock.FACING).getAxisDirection().getOffset();
        float angle = this.inUse > 0 && this.totalUseTicks > 0
            ? this.startAngle + (this.targetAngle - this.startAngle)
                * Math.min(this.totalUseTicks, this.totalUseTicks - this.inUse + partialTicks) / this.totalUseTicks
            : this.targetAngle;
        return angle * (this.backwards ? -1 : 1) * step;
    }

    public boolean activate(boolean sneak) {
        if (this.getTheoreticalSpeed() != 0 || this.inUse > 0 || this.cooldown > 0) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }

        double degreesPerTick = KineticBlockEntity.convertToAngular(this.getRotationSpeed());
        // Always overshoots by two ticks; the target angle is what stops it on the quarter.
        this.inUse = (int) Math.ceil(QUARTER / degreesPerTick) + 2;
        this.startAngle = ((int) this.independentAngle % QUARTER + 360) % QUARTER;
        this.targetAngle = Math.round((this.startAngle + QUARTER) / (float) QUARTER) * QUARTER;
        this.totalUseTicks = this.inUse;
        this.backwards = sneak;

        this.updateGeneratedRotation();
        this.cooldown = 4;
        return true;
    }

    private int getRotationSpeed() {
        return this.getBlockState().getBlock() instanceof HandCrankBlock crank ? crank.getRotationSpeed() : 32;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TotalUseTicks", this.totalUseTicks);
        tag.setInteger("StartAngle", this.startAngle);
        tag.setInteger("TargetAngle", this.targetAngle);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.totalUseTicks = tag.getInteger("TotalUseTicks");
        this.startAngle = tag.getInteger("StartAngle");
        this.targetAngle = tag.getInteger("TargetAngle");
        super.read(tag, clientPacket);
    }
}

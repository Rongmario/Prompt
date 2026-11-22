/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.motor;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;

/**
 * Drives its network at a set speed, with unlimited capacity.
 */
public class CreativeMotorBlockEntity extends GeneratingKineticBlockEntity {

    public static final int DEFAULT_SPEED = 32;

    private int generatedSpeed = DEFAULT_SPEED;

    @Override
    public void initialize() {
        super.initialize();
        // Nothing else would ever start a generator turning, since the propagator only reads a
        // component's speed and never asks what it generates.
        if (!this.hasSource() || this.getGeneratedSpeed() > this.getTheoreticalSpeed()) {
            this.updateGeneratedRotation();
        }
    }

    /**
     * Signed by which way the motor faces, so two motors pointing at each other fight rather than
     * agree.
     */
    @Override
    public float getGeneratedSpeed() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CreativeMotorBlock)) {
            return 0;
        }
        return convertToDirection(this.generatedSpeed, state.getValue(CreativeMotorBlock.FACING));
    }

    public void setGeneratedSpeed(int generatedSpeed) {
        if (this.generatedSpeed == generatedSpeed) {
            return;
        }
        this.generatedSpeed = generatedSpeed;
        this.updateGeneratedRotation();
    }

    @Override
    public float calculateAddedStressCapacity() {
        // Creative, so it never runs out. Recorded anyway, because the network reads it back when
        // a member unloads.
        this.lastCapacityProvided = Float.MAX_VALUE / 4.0F;
        return this.lastCapacityProvided;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasKey("GeneratedSpeed")) {
            this.generatedSpeed = tag.getInteger("GeneratedSpeed");
        }
        super.read(tag, clientPacket);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("GeneratedSpeed", this.generatedSpeed);
        return super.write(tag, clientPacket);
    }
}

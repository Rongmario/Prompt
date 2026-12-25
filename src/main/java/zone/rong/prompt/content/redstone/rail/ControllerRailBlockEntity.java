/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.rail;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds a controller rail's redstone power.
 *
 * <p>The shape and the direction fill 1.12.2's four metadata bits on their own, and the models never
 * look at the power, so it lives here rather than in the state. See {@code docs/divergences.md}.
 */
public class ControllerRailBlockEntity extends SmartBlockEntity {

    private int power;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public int getPower() {
        return this.power;
    }

    public void setPower(int power) {
        if (this.power == power) {
            return;
        }
        this.power = power;
        this.notifyUpdate();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setByte("Power", (byte) this.power);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.power = tag.getByte("Power");
        super.read(tag, clientPacket);
    }
}

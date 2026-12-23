/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.armor;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Pumps air while it is turned. The air goes with the tank when it is picked up.
 */
public class BacktankBlockEntity extends KineticBlockEntity {

    public int airLevel;

    private int airLevelTimer;

    /** The stack this was placed from, for its name, enchantments and wear. */
    private ItemStack item = ItemStack.EMPTY;

    public void setItem(ItemStack stack) {
        this.item = stack.copy();
        this.item.setCount(1);
        this.airLevel = BacktankUtil.getAir(stack);
        this.sendData();
    }

    public ItemStack getItem() {
        return this.item;
    }

    public int getComparatorOutput() {
        return this.airLevel == 0 ? 0 : 1 + this.airLevel * 14 / BacktankUtil.MAX_AIR;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getSpeed() == 0 || this.world.isRemote) {
            return;
        }
        if (this.airLevelTimer > 0) {
            this.airLevelTimer--;
            return;
        }
        if (this.airLevel == BacktankUtil.MAX_AIR) {
            return;
        }

        int previousOutput = this.getComparatorOutput();
        float speed = Math.abs(this.getSpeed());
        int increment = Math.max(1, Math.min(5, ((int) speed - 100) / 20));
        this.airLevel = Math.min(BacktankUtil.MAX_AIR, this.airLevel + increment);
        if (this.getComparatorOutput() != previousOutput) {
            this.world.updateComparatorOutputLevel(this.pos, this.getBlockType());
        }
        if (this.airLevel == BacktankUtil.MAX_AIR) {
            this.sendData();
        }
        // Faster rotation means a shorter wait between pumps, down to none at all.
        this.airLevelTimer = Math.max(0, Math.min(20, (int) (128.0F - speed / 5.0F) - 108));
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setInteger("Air", this.airLevel);
        result.setInteger("Timer", this.airLevelTimer);
        result.setTag("Item", this.item.writeToNBT(new NBTTagCompound()));
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.airLevel = tag.getInteger("Air");
        this.airLevelTimer = tag.getInteger("Timer");
        this.item = new ItemStack(tag.getCompoundTag("Item"));
    }
}

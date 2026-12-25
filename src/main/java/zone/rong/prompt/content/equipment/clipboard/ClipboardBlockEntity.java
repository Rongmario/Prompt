/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Keeps what is written on a clipboard hung on a wall.
 */
public class ClipboardBlockEntity extends SmartBlockEntity {

    private NBTTagCompound data = new NBTTagCompound();

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public NBTTagCompound getData() {
        return this.data;
    }

    public void setData(NBTTagCompound data) {
        this.data = data;
        this.markDirty();
        this.sendData();
    }

    /** The stack a player gets back when the clipboard is taken off the wall. */
    public ItemStack toItem(ItemStack base) {
        ItemStack stack = base.copy();
        if (!this.data.isEmpty()) {
            stack.setTagCompound(this.data.copy());
        }
        return stack;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setTag("Data", this.data);
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.data = tag.getCompoundTag("Data");
    }
}

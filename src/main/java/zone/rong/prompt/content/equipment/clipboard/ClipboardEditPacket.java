/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.clipboard;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * What a player wrote, on its way to the item in their hand or to the board on the wall.
 */
public class ClipboardEditPacket extends PromptPacket {

    private int hotbarSlot;

    @Nullable
    private BlockPos pos;

    private NBTTagCompound data;

    public ClipboardEditPacket() {}

    public ClipboardEditPacket(int hotbarSlot, @Nullable BlockPos pos, NBTTagCompound data) {
        this.hotbarSlot = hotbarSlot;
        this.pos = pos;
        this.data = data;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.hotbarSlot);
        buffer.writeBoolean(this.pos != null);
        if (this.pos != null) {
            buffer.writeBlockPos(this.pos);
        }
        buffer.writeCompoundTag(this.data);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hotbarSlot = buffer.readVarInt();
        this.pos = buffer.readBoolean() ? buffer.readBlockPos() : null;
        try {
            this.data = buffer.readCompoundTag();
        } catch (java.io.IOException error) {
            this.data = new NBTTagCompound();
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }

        if (this.pos != null) {
            if (sender.getDistanceSq(this.pos) > 64.0D
                || !(sender.world.getTileEntity(this.pos) instanceof ClipboardBlockEntity board)) {
                return;
            }
            board.setData(this.data);
            return;
        }

        if (this.hotbarSlot < 0 || this.hotbarSlot > 8) {
            return;
        }
        ItemStack held = sender.inventory.getStackInSlot(this.hotbarSlot);
        if (held.getItem() != net.minecraft.item.Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())) {
            return;
        }
        held.setTagCompound(this.data);
    }
}

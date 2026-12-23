/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.clipboard;

import java.util.List;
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

    private static final int MAX_PAGES = 64;

    private static final int MAX_LINES = 64;

    private static final int MAX_LINE_LENGTH = 256;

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
        if (sender == null || this.data == null) {
            return;
        }

        if (this.pos != null) {
            if (sender.getDistanceSq(this.pos) > 64.0D
                || !(sender.world.getTileEntity(this.pos) instanceof ClipboardBlockEntity board)) {
                return;
            }
            board.setData(this.writeOnto(board.getData().copy()));
            return;
        }

        if (this.hotbarSlot < 0 || this.hotbarSlot > 8) {
            return;
        }
        ItemStack held = sender.inventory.getStackInSlot(this.hotbarSlot);
        if (held.getItem() != net.minecraft.item.Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())) {
            return;
        }
        held.setTagCompound(this.writeOnto(
            held.hasTagCompound() ? held.getTagCompound() : new NBTTagCompound()));
    }

    /** Copies the pages alone, cut to size, so a client cannot set any other tag on the item. */
    private NBTTagCompound writeOnto(NBTTagCompound tag) {
        List<List<ClipboardEntry>> pages = ClipboardEntry.readPages(this.data).stream()
            .limit(MAX_PAGES)
            .map(page -> page.stream().limit(MAX_LINES).toList())
            .toList();
        for (List<ClipboardEntry> page : pages) {
            for (ClipboardEntry entry : page) {
                entry.text = entry.text.substring(0, Math.min(entry.text.length(), MAX_LINE_LENGTH));
                if (!entry.icon.isEmpty()) {
                    entry.icon = new ItemStack(entry.icon.getItem(), 1, entry.icon.getMetadata());
                }
            }
        }
        ClipboardEntry.writePages(tag, pages);
        return tag;
    }
}

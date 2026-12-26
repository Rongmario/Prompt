/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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

    /** How much further than their reach a player may be from the board they write on. */
    private static final double SLACK = 20.0D;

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
            double range = SLACK + sender.getEntityAttribute(EntityPlayer.REACH_DISTANCE)
                .getAttributeValue();
            if (!sender.world.isBlockLoaded(this.pos)
                || sender.getDistanceSqToCenter(this.pos) > range * range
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
        NBTTagCompound tag = this.writeOnto(
            held.hasTagCompound() ? held.getTagCompound() : new NBTTagCompound());
        held.setTagCompound(tag.isEmpty() ? null : tag);
    }

    /** Copies the pages alone, so a client cannot set any other tag on the item. */
    private NBTTagCompound writeOnto(NBTTagCompound tag) {
        List<List<ClipboardEntry>> pages = ClipboardEntry.readPages(this.data);
        if (pages.isEmpty()) {
            tag.removeTag("Pages");
        } else {
            ClipboardEntry.writePages(tag, pages);
        }
        if (this.data.hasKey("Page")) {
            tag.setInteger("Page", this.data.getInteger("Page"));
        }
        tag.removeTag("Editing");
        return tag;
    }
}

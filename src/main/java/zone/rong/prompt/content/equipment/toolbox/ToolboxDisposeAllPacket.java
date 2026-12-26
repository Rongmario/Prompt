/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Puts everything the player carries that a toolbox has a compartment for into it. */
public class ToolboxDisposeAllPacket extends PromptPacket {

    private BlockPos pos;

    public ToolboxDisposeAllPacket() {}

    public ToolboxDisposeAllPacket(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !ToolboxHandler.withinRange(sender, this.pos)
            || !(sender.world.getTileEntity(this.pos) instanceof ToolboxBlockEntity toolbox)) {
            return;
        }
        toolbox.inventory.inLimitedMode(inventory -> {
            for (int slot = 0; slot < sender.inventory.mainInventory.size(); slot++) {
                String key = String.valueOf(slot);
                NBTTagCompound data = ToolboxHandler.data(sender);
                if (data.hasKey(key)
                    && data.getCompoundTag(key).getLong("Pos") == this.pos.toLong()) {
                    ToolboxHandler.unequip(sender, slot, true);
                }
                ItemStack stack = sender.inventory.getStackInSlot(slot);
                ItemStack left = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
                if (left.getCount() != stack.getCount()) {
                    sender.inventory.setInventorySlotContents(slot, left);
                }
            }
        });
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.RangedWrapper;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A player picked a compartment for a hotbar slot, or gave one back. A compartment of -1 is a
 * hand-back.
 */
public class ToolboxEquipPacket extends PromptPacket {

    private BlockPos pos;
    private int compartment;
    private int hotbarSlot;

    public ToolboxEquipPacket() {}

    public ToolboxEquipPacket(BlockPos pos, int compartment, int hotbarSlot) {
        this.pos = pos;
        this.compartment = compartment;
        this.hotbarSlot = hotbarSlot;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.compartment + 1);
        buffer.writeVarInt(this.hotbarSlot);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.compartment = buffer.readVarInt() - 1;
        this.hotbarSlot = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || this.hotbarSlot < 0 || this.hotbarSlot > 8) {
            return;
        }

        if (this.compartment < 0) {
            ToolboxHandler.unequip(sender, this.hotbarSlot, false);
            return;
        }
        if (this.compartment >= ToolboxInventory.COMPARTMENTS
            || !ToolboxHandler.withinRange(sender, this.pos)) {
            return;
        }

        TileEntity blockEntity = sender.world.getTileEntity(this.pos);
        if (!(blockEntity instanceof ToolboxBlockEntity toolbox)) {
            return;
        }
        ItemStack filter = toolbox.inventory.filters.get(this.compartment);
        if (filter.isEmpty() || toolbox.inventory.getStackInSlot(
            this.compartment * ToolboxInventory.STACKS_PER_COMPARTMENT).isEmpty()) {
            return;
        }

        ToolboxHandler.unequip(sender, this.hotbarSlot, false);
        ItemStack held = sender.inventory.getStackInSlot(this.hotbarSlot);
        if (!held.isEmpty() && !ToolboxInventory.canItemsShareCompartment(held, filter)
            && !this.stow(sender, toolbox, held)) {
            return;
        }

        ToolboxHandler.equip(sender, this.hotbarSlot, this.pos, this.compartment);
        toolbox.connectPlayer(this.compartment, sender, this.hotbarSlot);
    }

    /**
     * Clears the hotbar slot into the compartments that already hold the same item, then into the
     * rest of the player's inventory. What fits in neither stays, and the slot is not borrowed.
     */
    private boolean stow(EntityPlayer player, ToolboxBlockEntity toolbox, ItemStack held) {
        toolbox.inventory.inLimitedMode(inventory -> {
            ItemStack left = ItemHandlerHelper.insertItemStacked(inventory, held, false);
            left = ItemHandlerHelper.insertItemStacked(new RangedWrapper(
                new InvWrapper(player.inventory), 9, 36), left, false);
            player.inventory.setInventorySlotContents(this.hotbarSlot, left);
        });
        return player.inventory.getStackInSlot(this.hotbarSlot).isEmpty();
    }
}

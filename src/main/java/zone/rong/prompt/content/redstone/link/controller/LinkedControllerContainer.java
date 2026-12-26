/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;

/** The controller's twelve frequency slots, a column of two to each key. */
public class LinkedControllerContainer extends GhostItemContainer {

    /** The button id that empties every slot. */
    public static final int CLEAR = 0;

    public final ItemStack controller;

    public LinkedControllerContainer(EntityPlayer player) {
        super(player, LinkedControllerItem.SLOTS * 2);
        this.controller = player.getHeldItem(EnumHand.MAIN_HAND);
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            this.ghosts.setStackInSlot(slot,
                LinkedControllerItem.getFrequencyItem(this.controller, slot));
            int column = slot / 2;
            this.addSlotToContainer(new SlotItemHandler(this.ghosts, slot,
                12 + column * 24 + (column >= 4 ? 11 : 0), 34 + slot % 2 * 18));
        }
        this.addPlayerSlots(player.inventory, 8, 131);
    }

    @Override
    protected void save() {
        if (this.player.world.isRemote) {
            return;
        }
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            LinkedControllerItem.setFrequencyItem(this.controller, slot,
                this.ghosts.getStackInSlot(slot));
        }
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        if (id != CLEAR) {
            return false;
        }
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            this.ghosts.setStackInSlot(slot, ItemStack.EMPTY);
        }
        this.save();
        this.detectAndSendChanges();
        return true;
    }

    /** The controller being edited stays in the hand. */
    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        if (slotId >= 0 && slotId < this.inventorySlots.size()
            && this.inventorySlots.get(slotId).getStack() == this.controller
            || clickType == ClickType.SWAP && dragType == player.inventory.currentItem) {
            return ItemStack.EMPTY;
        }
        return super.slotClick(slotId, dragType, clickType, player);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player.getHeldItem(EnumHand.MAIN_HAND) == this.controller;
    }
}

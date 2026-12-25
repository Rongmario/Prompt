/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * The filter's own eighteen slots. They hold ghost items, so clicking one sets or clears it
 * instead of picking anything up.
 */
public class FilterContainer extends Container {

    private final EntityPlayer player;

    private final EnumHand hand;

    private final ItemStackHandler ghosts = new ItemStackHandler(FilterItem.SLOTS);

    public FilterContainer(InventoryPlayer inventory, EnumHand hand) {
        this.player = inventory.player;
        this.hand = hand;

        List<ItemStack> items = FilterItem.getItems(this.filter());
        for (int slot = 0; slot < Math.min(FilterItem.SLOTS, items.size()); slot++) {
            this.ghosts.setStackInSlot(slot, items.get(slot));
        }

        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new SlotItemHandler(this.ghosts, row * 9 + column,
                    8 + column * 18, 20 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(inventory, column + row * 9 + 9,
                    8 + column * 18, 72 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlotToContainer(new Slot(inventory, column, 8 + column * 18, 130));
        }
    }

    public ItemStack filter() {
        return this.player.getHeldItem(this.hand);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return FilterItem.isFilter(this.filter());
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        if (slotId < 0 || slotId >= FilterItem.SLOTS) {
            return super.slotClick(slotId, dragType, clickType, player);
        }

        ItemStack held = player.inventory.getItemStack();
        ItemStack ghost = held.isEmpty() ? ItemStack.EMPTY : held.copy();
        if (!ghost.isEmpty()) {
            ghost.setCount(1);
        }
        this.ghosts.setStackInSlot(slotId, ghost);
        this.save();
        return ItemStack.EMPTY;
    }

    /** Gathering a stack by double-clicking would take the ghosts out as real items. */
    @Override
    public boolean canMergeSlot(ItemStack stack, Slot slot) {
        return slot.inventory == this.player.inventory;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        // Shift-clicking an item from the inventory copies it into the first free slot.
        Slot slot = this.inventorySlots.get(index);
        if (index < FilterItem.SLOTS || slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        for (int target = 0; target < FilterItem.SLOTS; target++) {
            if (!this.ghosts.getStackInSlot(target).isEmpty()) {
                continue;
            }
            ItemStack ghost = slot.getStack().copy();
            ghost.setCount(1);
            this.ghosts.setStackInSlot(target, ghost);
            this.save();
            break;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.save();
    }

    private void save() {
        ItemStack filter = this.filter();
        if (!FilterItem.isFilter(filter)) {
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < FilterItem.SLOTS; slot++) {
            ItemStack ghost = this.ghosts.getStackInSlot(slot);
            if (!ghost.isEmpty()) {
                items.add(ghost);
            }
        }
        FilterItem.setItems(filter, items);
    }
}

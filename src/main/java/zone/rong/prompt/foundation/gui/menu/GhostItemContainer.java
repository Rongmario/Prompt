/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.menu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A menu whose first slots hold ghosts, copies of items that nobody owns. A subclass adds those
 * slots, then the player's.
 */
public abstract class GhostItemContainer extends Container {

    protected final EntityPlayer player;

    protected final ItemStackHandler ghosts;

    protected GhostItemContainer(EntityPlayer player, int size) {
        this.player = player;
        this.ghosts = new ItemStackHandler(size);
    }

    protected void addPlayerSlots(InventoryPlayer inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(inventory, column + row * 9 + 9,
                    x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlotToContainer(new Slot(inventory, column, x + column * 18, y + 58));
        }
    }

    public int ghostSlots() {
        return this.ghosts.getSlots();
    }

    /** Whether the player may put a ghost in this ghost slot. */
    public boolean isEditable(int slot) {
        return true;
    }

    public void setGhost(int slot, ItemStack stack) {
        ItemStack ghost = stack.copy();
        if (!ghost.isEmpty()) {
            ghost.setCount(1);
        }
        this.ghosts.setStackInSlot(slot, ghost);
        this.save();
    }

    /** Where a shift-clicked item goes, or -1. */
    protected int shiftTarget() {
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            if (this.ghosts.getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    protected void save() {}

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        if (slotId < 0 || slotId >= this.ghostSlots()) {
            return super.slotClick(slotId, dragType, clickType, player);
        }
        if (this.isEditable(slotId)) {
            this.setGhost(slotId, player.inventory.getItemStack());
        }
        return ItemStack.EMPTY;
    }

    /** Gathering a stack by double-clicking would take the ghosts out as real items. */
    @Override
    public boolean canMergeSlot(ItemStack stack, Slot slot) {
        return slot.inventory == this.player.inventory;
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return slot.inventory == this.player.inventory;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        int target = this.shiftTarget();
        if (index >= this.ghostSlots() && slot.getHasStack() && target >= 0) {
            this.setGhost(target, slot.getStack());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.save();
    }
}

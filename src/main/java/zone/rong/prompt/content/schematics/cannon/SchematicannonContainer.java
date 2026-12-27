/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class SchematicannonContainer extends Container {

    private static final int OWN_SLOTS = 5;

    public final SchematicannonBlockEntity cannon;

    public SchematicannonContainer(EntityPlayer player, SchematicannonBlockEntity cannon) {
        this.cannon = cannon;
        int[][] places = { { 15, 65 }, { 171, 65 }, { 134, 19 }, { 174, 19 }, { 15, 19 } };
        for (int slot = 0; slot < OWN_SLOTS; slot++) {
            this.addSlotToContainer(new SlotItemHandler(cannon.inventory, slot, places[slot][0], places[slot][1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(player.inventory, column + row * 9 + 9,
                    37 + column * 18, 161 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlotToContainer(new Slot(player.inventory, column, 37 + column * 18, 219));
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack().copy();
        ItemStack moved = stack.copy();
        if (index < OWN_SLOTS
            ? !this.mergeItemStack(stack, OWN_SLOTS, this.inventorySlots.size(), true)
            : !this.insert(stack)) {
            return ItemStack.EMPTY;
        }
        slot.putStack(stack);
        slot.onSlotChanged();
        return moved;
    }

    private boolean insert(ItemStack stack) {
        for (int slot = 0; slot < OWN_SLOTS; slot++) {
            if (this.cannon.inventory.isItemValid(slot, stack) && this.mergeItemStack(stack, slot, slot + 1, false)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.cannon.isInvalid() && player.getDistanceSqToCenter(this.cannon.getPos()) <= 64;
    }
}

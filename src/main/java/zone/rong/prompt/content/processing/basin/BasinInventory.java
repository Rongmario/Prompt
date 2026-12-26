/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.foundation.item.SmartInventory;

/**
 * The basin's nine slots, one item kind per slot.
 *
 * <p>A slot refuses a stack another slot already holds, so every kind of item collects in one
 * place. A recipe takes one of each ingredient, and a basin spread across nine half filled slots
 * would hold far less than it looks like it does.
 */
public class BasinInventory extends SmartInventory {

    private final BasinBlockEntity basin;

    public BasinInventory(int slots, BasinBlockEntity basin) {
        super(slots, basin, 64);
        this.basin = basin;
    }

    /** Set while a packager unpacks, which may fill several slots with one item. */
    public boolean packagerMode;

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        for (int other = 0; other < this.getSlots(); other++) {
            if (!this.packagerMode && other != slot
                && ItemHandlerHelper.canItemStacksStack(this.getStackInSlot(other), stack)) {
                return stack;
            }
        }
        return super.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack extracted = super.extractItem(slot, amount, simulate);
        if (!simulate && !extracted.isEmpty()) {
            this.basin.notifyChangeOfContents();
        }
        return extracted;
    }
}

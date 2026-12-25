/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * A chute holds one stack, so this is a single slot that only fills while the chute is empty.
 */
public class ChuteItemHandler implements IItemHandler {

    private final ChuteBlockEntity chute;

    public ChuteItemHandler(ChuteBlockEntity chute) {
        this.chute = chute;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.chute.getItem();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.chute.canAcceptItem(stack)) {
            return stack;
        }
        if (!simulate) {
            this.chute.setItem(stack.copy());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack held = this.chute.getItem();
        if (held.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = held.copy();
        ItemStack extracted = remaining.splitStack(amount);
        if (!simulate) {
            this.chute.setItem(remaining);
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.crate;

import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * An endless source of one item, and a sink that swallows whatever goes in. The creative
 * crate hands this out, so a machine pulling from it never runs dry.
 */
public class BottomlessItemHandler implements IItemHandler {

    private final Supplier<ItemStack> supplied;

    public BottomlessItemHandler(Supplier<ItemStack> supplied) {
        this.supplied = supplied;
    }

    @Override
    public int getSlots() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        ItemStack stack = this.supplied.get();
        if (slot == 1 || stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack full = stack.copy();
        full.setCount(full.getMaxStackSize());
        return full;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack stack = this.supplied.get();
        if (slot == 1 || stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack extracted = stack.copy();
        extracted.setCount(Math.min(stack.getMaxStackSize(), amount));
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }
}

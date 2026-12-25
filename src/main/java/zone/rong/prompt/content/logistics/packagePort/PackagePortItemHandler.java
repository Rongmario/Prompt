/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * What a funnel or a belt sees of a package port. Only packages addressed to the port get in or
 * out, since nothing else has arrived there.
 */
public class PackagePortItemHandler implements IItemHandler {

    private final PackagePortBlockEntity port;

    public PackagePortItemHandler(PackagePortBlockEntity port) {
        this.port = port;
    }

    @Override
    public int getSlots() {
        return this.port.inventory.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.port.inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.port.acceptsPackage(stack)) {
            return stack;
        }
        ItemStack remainder = this.port.inventory.insertItem(slot, stack, simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            this.port.markDirty();
            this.port.sendData();
        }
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!this.port.acceptsPackage(this.port.inventory.getStackInSlot(slot))) {
            return ItemStack.EMPTY;
        }
        ItemStack extracted = this.port.inventory.extractItem(slot, amount, simulate);
        if (!simulate && !extracted.isEmpty()) {
            this.port.markDirty();
            this.port.sendData();
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * What a funnel or a belt sees of a package port. Only packages addressed to the port get in, and
 * nothing is pulled back out, since a port's whole job is to hold its deliveries.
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
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;

/** A structure's inventory, which only gives and takes while the two interfaces are joined. */
class InterfaceItemHandler implements IItemHandlerModifiable {

    private final PortableStorageInterfaceBlockEntity owner;
    private final IItemHandlerModifiable wrapped;

    InterfaceItemHandler(PortableStorageInterfaceBlockEntity owner, IItemHandlerModifiable wrapped) {
        this.owner = owner;
        this.wrapped = wrapped;
    }

    @Override
    public int getSlots() {
        return this.wrapped.getSlots();
    }

    @Override
    @Nonnull
    public ItemStack getStackInSlot(int slot) {
        return this.wrapped.getStackInSlot(slot);
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
        this.wrapped.setStackInSlot(slot, stack);
    }

    @Override
    @Nonnull
    public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
        if (!this.owner.canTransfer()) {
            return stack;
        }
        ItemStack remainder = this.wrapped.insertItem(slot, stack, simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            this.owner.onContentTransferred();
        }
        return remainder;
    }

    @Override
    @Nonnull
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!this.owner.canTransfer()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = this.wrapped.extractItem(slot, amount, simulate);
        if (!simulate && !taken.isEmpty()) {
            this.owner.onContentTransferred();
        }
        return taken;
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.wrapped.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        return this.wrapped.isItemValid(slot, stack);
    }
}

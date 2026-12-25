/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * Slot zero is what the deployer holds. The rest are its overflow, which can only be taken out.
 *
 * <p>Insertion only lands in slot zero, and only stacks with what is already there, so a hopper
 * tops the arm up rather than replacing what it is using. With a filter set, what matches it stays
 * in the hand.
 */
public class DeployerItemHandler implements IItemHandlerModifiable {

    private static final int OVERFLOW_SLOTS = 10;

    private final DeployerBlockEntity deployer;

    public DeployerItemHandler(DeployerBlockEntity deployer) {
        this.deployer = deployer;
    }

    @Override
    public int getSlots() {
        return 1 + OVERFLOW_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot == 0) {
            return this.deployer.heldItem;
        }
        int index = slot - 1;
        return index < this.deployer.getOverflowItems().size()
            ? this.deployer.getOverflowItems().get(index) : ItemStack.EMPTY;
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (slot == 0) {
            this.deployer.onExtract(stack);
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || !this.deployer.getFiltering().test(stack)) {
            return stack;
        }

        ItemStack held = this.deployer.heldItem;
        if (held.isEmpty()) {
            if (!simulate) {
                this.deployer.onExtract(stack);
            }
            return ItemStack.EMPTY;
        }

        if (!ItemHandlerHelper.canItemStacksStack(held, stack)) {
            return stack;
        }

        int room = Math.min(held.getMaxStackSize(), this.getSlotLimit(slot)) - held.getCount();
        if (room <= 0) {
            return stack;
        }

        int moved = Math.min(room, stack.getCount());
        if (!simulate) {
            ItemStack grown = held.copy();
            grown.grow(moved);
            this.deployer.onExtract(grown);
        }

        ItemStack remainder = stack.copy();
        remainder.shrink(moved);
        return remainder.isEmpty() ? ItemStack.EMPTY : remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount == 0) {
            return ItemStack.EMPTY;
        }
        if (slot == 0) {
            return this.extractHeld(amount, simulate);
        }

        int index = slot - 1;
        if (index >= this.deployer.getOverflowItems().size()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = this.deployer.getOverflowItems().get(index);
        int taken = Math.min(amount, stack.getCount());
        ItemStack extracted = stack.copy();
        extracted.setCount(taken);

        if (!simulate) {
            if (taken == stack.getCount()) {
                this.deployer.getOverflowItems().remove(index);
            } else {
                stack.shrink(taken);
            }
            this.deployer.markDirty();
            this.deployer.sendData();
        }
        return extracted;
    }

    private ItemStack extractHeld(int amount, boolean simulate) {
        ItemStack held = this.deployer.heldItem;
        FilteringBehaviour filtering = this.deployer.getFiltering();
        if (held.isEmpty() || !filtering.isEmpty() && filtering.test(held)) {
            return ItemStack.EMPTY;
        }
        ItemStack remainder = held.copy();
        ItemStack extracted = remainder.splitStack(amount);
        if (!simulate) {
            this.deployer.onExtract(remainder);
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }
}

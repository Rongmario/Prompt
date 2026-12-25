/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * One belt segment seen as a one slot inventory, so a hopper or a pipe can put something on the
 * belt without knowing anything about runs or offsets.
 */
public class ItemHandlerBeltSegment implements IItemHandler {

    private final BeltInventory beltInventory;
    private final int offset;

    public ItemHandlerBeltSegment(BeltInventory beltInventory, int offset) {
        this.beltInventory = beltInventory;
        this.offset = offset;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        TransportedItemStack stackAtOffset = this.beltInventory.getStackAtOffset(this.offset);
        return stackAtOffset == null ? ItemStack.EMPTY : stackAtOffset.stack;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.beltInventory.canInsertAt(this.offset)) {
            return stack;
        }
        if (!simulate) {
            TransportedItemStack newStack = new TransportedItemStack(stack);
            newStack.insertedAt = this.offset;
            newStack.beltPosition =
                this.offset + 0.5F + (this.beltInventory.beltMovementPositive ? -1 : 1) / 16.0F;
            newStack.prevBeltPosition = newStack.beltPosition;
            this.beltInventory.addItem(newStack);
            this.beltInventory.belt.markDirty();
            this.beltInventory.belt.sendData();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        TransportedItemStack transported = this.beltInventory.getStackAtOffset(this.offset);
        if (transported == null) {
            return ItemStack.EMPTY;
        }

        amount = Math.min(amount, transported.stack.getCount());
        ItemStack extracted =
            simulate ? transported.stack.copy().splitStack(amount) : transported.stack.splitStack(amount);
        if (!simulate) {
            if (transported.stack.isEmpty()) {
                this.beltInventory.toRemove.add(transported);
            } else {
                this.beltInventory.belt.notifyUpdate();
            }
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }
}

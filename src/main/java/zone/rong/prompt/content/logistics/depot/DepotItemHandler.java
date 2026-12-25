/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;

/**
 * The depot as an inventory. Slot zero is the item on top; the rest are the output buffer, which
 * only a processing machine fills.
 */
public class DepotItemHandler implements IItemHandler {

    private static final int MAIN_SLOT = 0;

    private final DepotBehaviour behaviour;

    public DepotItemHandler(DepotBehaviour behaviour) {
        this.behaviour = behaviour;
    }

    @Override
    public int getSlots() {
        return 9;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot == MAIN_SLOT ? this.behaviour.getHeldItemStack()
            : this.behaviour.processingOutputBuffer.getStackInSlot(slot - 1);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != MAIN_SLOT) {
            return stack;
        }
        if (!this.behaviour.canMergeItems()
            && (!this.behaviour.getHeldItemStack().isEmpty() || !this.behaviour.isOutputEmpty())) {
            return stack;
        }
        return this.behaviour.insert(new TransportedItemStack(stack), simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != MAIN_SLOT) {
            return this.behaviour.processingOutputBuffer.extractItem(slot - 1, amount, simulate);
        }
        TransportedItemStack held = this.behaviour.heldItem;
        // A machine working on the item keeps it until it lets go.
        if (held == null || held.locked) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = held.stack.copy();
        ItemStack extracted = remaining.splitStack(amount);
        if (!simulate) {
            held.stack = remaining;
            if (remaining.isEmpty()) {
                this.behaviour.heldItem = null;
            }
            this.behaviour.blockEntity.markDirty();
            this.behaviour.blockEntity.sendData();
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot == MAIN_SLOT ? this.behaviour.getMaxStackSize() : 64;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

import java.util.function.IntConsumer;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.foundation.blockEntity.SyncedBlockEntity;

/**
 * An inventory that syncs its owner on a change and can have insertion or extraction turned off.
 *
 * <p>A machine's output inventory forbids insertion from outside while still being filled by the
 * machine itself, which is what the gates are for.
 */
public class SmartInventory extends ItemStackHandler {

    protected final SyncedBlockEntity blockEntity;

    protected boolean insertionAllowed = true;
    protected boolean extractionAllowed = true;
    protected int stackSize;

    private IntConsumer updateCallback = slot -> {};

    public SmartInventory(int slots, SyncedBlockEntity blockEntity) {
        this(slots, blockEntity, 64);
    }

    public SmartInventory(int slots, SyncedBlockEntity blockEntity, int stackSize) {
        super(slots);
        this.blockEntity = blockEntity;
        this.stackSize = stackSize;
    }

    public SmartInventory whenContentsChanged(IntConsumer callback) {
        this.updateCallback = callback;
        return this;
    }

    public SmartInventory withMaxStackSize(int stackSize) {
        this.stackSize = stackSize;
        return this;
    }

    public SmartInventory forbidInsertion() {
        this.insertionAllowed = false;
        return this;
    }

    public SmartInventory allowInsertion() {
        this.insertionAllowed = true;
        return this;
    }

    public SmartInventory forbidExtraction() {
        this.extractionAllowed = false;
        return this;
    }

    public SmartInventory allowExtraction() {
        this.extractionAllowed = true;
        return this;
    }

    public boolean isEmpty() {
        for (int slot = 0; slot < this.getSlots(); slot++) {
            if (!this.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public void clear() {
        for (int slot = 0; slot < this.getSlots(); slot++) {
            this.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.stackSize;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return this.insertionAllowed ? super.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return this.extractionAllowed ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    protected void onContentsChanged(int slot) {
        super.onContentsChanged(slot);
        this.updateCallback.accept(slot);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
    }
}

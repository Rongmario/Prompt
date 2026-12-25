/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import zone.rong.prompt.content.logistics.box.PackageItem;

/**
 * The packager's one slot: a box put in is unpacked, and the box it made is taken out.
 */
public class PackagerItemHandler implements IItemHandlerModifiable {

    private final PackagerBlockEntity blockEntity;

    public PackagerItemHandler(PackagerBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.blockEntity.heldBox;
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (slot != 0) {
            return;
        }
        this.blockEntity.heldBox = stack;
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.blockEntity.heldBox.isEmpty()
            || !this.blockEntity.queuedExitingPackages.isEmpty()
            || !this.isItemValid(slot, stack)
            || !this.blockEntity.unwrapBox(stack, true)) {
            return stack;
        }
        if (!simulate) {
            this.blockEntity.unwrapBox(stack, false);
        }
        ItemStack remainder = stack.copy();
        remainder.shrink(1);
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount == 0 || this.blockEntity.animationTicks != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack box = this.blockEntity.heldBox;
        if (!simulate) {
            this.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return box;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        return PackageItem.isPackage(stack);
    }
}

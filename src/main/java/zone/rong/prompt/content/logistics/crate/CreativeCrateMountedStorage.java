/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.crate;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.ItemHandlerHelper;

import zone.rong.prompt.api.contraption.storage.MountedItemStorage;
import zone.rong.prompt.api.contraption.storage.MountedItemStorageType;

/** An endless supply of the filtered item in one slot, and a second that swallows anything. */
public class CreativeCrateMountedStorage extends MountedItemStorage {

    private final ItemStack supplied;
    private final ItemStack shown;

    public CreativeCrateMountedStorage(MountedItemStorageType type, ItemStack supplied) {
        super(type);
        this.supplied = supplied.copy();
        this.shown = ItemHandlerHelper.copyStackWithSize(supplied, supplied.getMaxStackSize());
    }

    public static CreativeCrateMountedStorage read(MountedItemStorageType type, NBTTagCompound tag) {
        return new CreativeCrateMountedStorage(type, new ItemStack(tag));
    }

    @Override
    public void unmount(TileEntity blockEntity) {}

    @Override
    public NBTTagCompound write() {
        return this.supplied.writeToNBT(new NBTTagCompound());
    }

    @Override
    public int getSlots() {
        return 2;
    }

    @Override
    @Nonnull
    public ItemStack getStackInSlot(int slot) {
        return slot == 0 ? this.shown : ItemStack.EMPTY;
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {}

    @Override
    @Nonnull
    public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    @Nonnull
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return slot == 0 && !this.supplied.isEmpty()
            ? ItemHandlerHelper.copyStackWithSize(this.supplied,
                Math.min(amount, this.supplied.getMaxStackSize()))
            : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }
}

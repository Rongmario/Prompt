/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.ItemStackHandler;

import zone.rong.prompt.api.contraption.storage.MountedItemStorageType;
import zone.rong.prompt.api.contraption.storage.SyncedMountedStorage;
import zone.rong.prompt.content.contraptions.storage.SimpleMountedStorage;

/** The one stack on a depot, which can be seen lying there while it moves. */
public class DepotMountedStorage extends SimpleMountedStorage implements SyncedMountedStorage {

    private ItemStack synced;

    public DepotMountedStorage(MountedItemStorageType type, ItemStackHandler handler) {
        super(type, handler);
        this.synced = this.getStackInSlot(0).copy();
    }

    public static DepotMountedStorage read(MountedItemStorageType type, NBTTagCompound tag) {
        ItemStackHandler handler = new ItemStackHandler(1);
        handler.deserializeNBT(tag);
        return new DepotMountedStorage(type, handler);
    }

    @Override
    public boolean isDirty() {
        return !ItemStack.areItemStacksEqual(this.synced, this.getStackInSlot(0));
    }

    @Override
    public void markClean() {
        this.synced = this.getStackInSlot(0).copy();
    }

    @Override
    public void afterSync(TileEntity blockEntity) {
        this.unmount(blockEntity);
    }
}

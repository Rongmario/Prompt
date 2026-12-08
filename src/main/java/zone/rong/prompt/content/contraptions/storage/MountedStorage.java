/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One inventory riding a contraption.
 *
 * <p>Create needs a registry of storage types, because a modern block entity's inventory is its own
 * class with no shared interface to copy through. 1.12.2 has the item handler capability, which
 * every inventory block and every vanilla container already exposes, so the contents copy straight
 * across and any inventory works without being registered.
 *
 * <p>The captured block entity data still holds the same items. This is the authority while the
 * structure moves and on the way back out, so a chest emptied in the air stays empty.
 */
public class MountedStorage {

    private final ItemStackHandler handler;

    public MountedStorage(TileEntity blockEntity) {
        IItemHandler source = capability(blockEntity);
        this.handler = new ItemStackHandler(source == null ? 0 : source.getSlots());
        if (source == null) {
            return;
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            this.handler.setStackInSlot(slot, source.getStackInSlot(slot).copy());
        }
    }

    private MountedStorage(ItemStackHandler handler) {
        this.handler = handler;
    }

    public static boolean canUseAsStorage(@Nullable TileEntity blockEntity) {
        IItemHandler handler = capability(blockEntity);
        return handler instanceof IItemHandlerModifiable && handler.getSlots() > 0;
    }

    public static MountedStorage read(NBTTagCompound tag) {
        ItemStackHandler handler = new ItemStackHandler();
        handler.deserializeNBT(tag);
        return new MountedStorage(handler);
    }

    private static @Nullable IItemHandler capability(@Nullable TileEntity blockEntity) {
        return blockEntity == null ? null
            : blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
    }

    public IItemHandlerModifiable getHandler() {
        return this.handler;
    }

    /**
     * Writes what the inventory holds now into the block that has just been placed back. A target
     * of a different size is left alone, which is what happens when a block is swapped mid-flight.
     */
    public void unmount(TileEntity blockEntity) {
        IItemHandler target = capability(blockEntity);
        if (!(target instanceof IItemHandlerModifiable modifiable)
            || target.getSlots() != this.handler.getSlots()) {
            return;
        }
        for (int slot = 0; slot < this.handler.getSlots(); slot++) {
            modifiable.setStackInSlot(slot, this.handler.getStackInSlot(slot));
        }
    }

    public NBTTagCompound write() {
        return this.handler.serializeNBT();
    }
}

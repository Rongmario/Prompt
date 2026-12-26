/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import zone.rong.prompt.content.logistics.box.PackageItem;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.trains.GlobalRailwayManager;

/**
 * A postbox as its station knows it. The buffer mirrors the box, so that trains can still trade
 * with it while its chunk is unloaded.
 */
public class GlobalPackagePort {

    /** Null for a port that only sends. */
    public @Nullable String address;

    public final ItemStackHandler offlineBuffer =
        new ItemStackHandler(PackagePortBlockEntity.SLOTS);

    /** Set once a train has changed the buffer, which the box then has to take back. */
    public boolean primed;

    private boolean restoring;

    public void save(IItemHandlerModifiable inventory) {
        if (!this.restoring && !this.primed) {
            this.copy(inventory, this.offlineBuffer);
            GlobalRailwayManager.get().markTracksDirty();
        }
    }

    public void restore(IItemHandlerModifiable inventory) {
        if (!this.primed) {
            return;
        }
        this.restoring = true;
        this.copy(this.offlineBuffer, inventory);
        this.restoring = false;
        this.primed = false;
        GlobalRailwayManager.get().markTracksDirty();
    }

    private void copy(IItemHandlerModifiable from, IItemHandlerModifiable to) {
        for (int slot = 0; slot < to.getSlots(); slot++) {
            ItemStack stack = from.getStackInSlot(slot);
            to.setStackInSlot(slot, stack.copy());
        }
    }

    public boolean accepts(ItemStack box) {
        return this.address != null && PackageItem.matchAddress(box, this.address);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.address != null) {
            tag.setString("Address", this.address);
        }
        tag.setTag("Buffer", this.offlineBuffer.serializeNBT());
        tag.setBoolean("Primed", this.primed);
        return tag;
    }

    public static GlobalPackagePort read(NBTTagCompound tag) {
        GlobalPackagePort port = new GlobalPackagePort();
        port.address = tag.hasKey("Address") ? tag.getString("Address") : null;
        port.offlineBuffer.deserializeNBT(tag.getCompoundTag("Buffer"));
        port.primed = tag.getBoolean("Primed");
        return port;
    }
}

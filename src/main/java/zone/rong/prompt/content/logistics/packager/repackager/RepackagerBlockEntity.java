/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.packager.repackager;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;

/**
 * The repackager. It pours the packages it is fed into a buffer and sends out full ones.
 *
 * <p>Create's reassembles the fragments of one order by the order id written into each box, and
 * can split the result along the recipes the order was made of. Prompt's packages carry no order
 * id, so this one pools whatever arrives and packs it tight. See {@code docs/divergences.md}.
 */
public class RepackagerBlockEntity extends PackagerBlockEntity {

    private static final int BUFFER_SLOTS = 27;

    private final ItemStackHandler buffer = new ItemStackHandler(BUFFER_SLOTS);

    private String bufferedAddress = "";

    /** Takes a box apart into the buffer instead of into an inventory. */
    @Override
    public boolean unwrapBox(ItemStack box, boolean simulate) {
        if (this.animationTicks > 0) {
            return false;
        }
        List<ItemStack> items = PackageItem.getContentsAsList(box);
        for (ItemStack stack : items) {
            if (!ItemHandlerHelper.insertItemStacked(this.buffer, stack.copy(), true).isEmpty()) {
                return false;
            }
        }
        if (simulate) {
            return true;
        }
        for (ItemStack stack : items) {
            ItemHandlerHelper.insertItemStacked(this.buffer, stack.copy(), false);
        }
        String address = PackageItem.getAddress(box);
        if (!address.isEmpty()) {
            this.bufferedAddress = address;
        }
        this.previouslyUnwrapped = box.copy();
        this.animationInward = true;
        this.animationTicks = CYCLE;
        this.markDirty();
        this.sendData();
        return true;
    }

    /** Packs one box out of the buffer, keeping the address the fragments came with. */
    @Override
    public void attemptToSend(@Nullable List<PackagingRequest> queuedRequests) {
        if (!this.heldBox.isEmpty() || this.animationTicks != 0) {
            return;
        }
        ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
        boolean anyItemPresent = false;

        for (int slot = 0; slot < this.buffer.getSlots(); slot++) {
            ItemStack stack = this.buffer.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int leftovers = ItemHandlerHelper.insertItemStacked(contents, stack.copy(), false)
                .getCount();
            int transferred = stack.getCount() - leftovers;
            if (transferred == 0) {
                continue;
            }
            anyItemPresent = true;
            this.buffer.extractItem(slot, transferred, false);
        }

        if (!anyItemPresent) {
            return;
        }

        ItemStack createdBox = PackageItem.containing(contents);
        if (!this.bufferedAddress.isEmpty()) {
            PackageItem.addAddress(createdBox, this.bufferedAddress);
        }
        if (this.buffer.getStackInSlot(0).isEmpty()) {
            this.bufferedAddress = "";
        }

        this.heldBox = createdBox;
        this.animationInward = false;
        this.animationTicks = CYCLE;
        this.markDirty();
        this.sendData();
    }

    /** Keeps sending as long as the buffer holds anything, with no pulse needed. */
    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || this.animationTicks != 0 || !this.heldBox.isEmpty()
            || !this.queuedExitingPackages.isEmpty()) {
            return;
        }
        for (int slot = 0; slot < this.buffer.getSlots(); slot++) {
            if (!this.buffer.getStackInSlot(slot).isEmpty()) {
                this.attemptToSend(null);
                return;
            }
        }
    }

    @Override
    public void remove() {
        super.remove();
        for (int slot = 0; slot < this.buffer.getSlots(); slot++) {
            ItemStack stack = this.buffer.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(this.world,
                    this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, stack);
            }
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Buffer", this.buffer.serializeNBT());
        tag.setString("BufferedAddress", this.bufferedAddress);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.buffer.deserializeNBT(tag.getCompoundTag("Buffer"));
        this.bufferedAddress = tag.getString("BufferedAddress");
    }

    /** Nothing sits behind a repackager, so it has no stock to offer a network. */
    @Override
    public zone.rong.prompt.content.logistics.packager.InventorySummary getAvailableItems() {
        return new zone.rong.prompt.content.logistics.packager.InventorySummary();
    }

    public List<BigItemStack> getBufferedPackages() {
        return this.queuedExitingPackages;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.item.SmartInventory;

/**
 * Shared base of the postbox and the frogport. It holds packages addressed to it and hands them
 * on to whatever the subclass points at.
 *
 * <p>Create routes packages over chain conveyors with a registry of target types, and lets a
 * player pick the port's target with a screen. Prompt's port takes packages through its item
 * handler, and a frogport serves the inventory it was placed against.
 */
public abstract class PackagePortBlockEntity extends SmartBlockEntity {

    public static final int SLOTS = 18;

    public String addressFilter = "";

    public boolean acceptsPackages = true;

    public SmartInventory inventory;

    public @Nullable PackagePortTarget target;

    private final IItemHandler handler = new PackagePortItemHandler(this);

    protected PackagePortBlockEntity() {
        this.inventory = new SmartInventory(SLOTS, this);
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public boolean isBackedUp() {
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            if (this.inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The address the port takes boxes for, or null when it only sends. */
    public @Nullable String getFilterString() {
        return this.acceptsPackages ? this.addressFilter : null;
    }

    public void setTarget(PackagePortTarget target) {
        if (this.target != null) {
            this.target.deregister(this);
        }
        this.target = target;
        target.register(this);
        this.notifyUpdate();
    }

    public IItemHandler getItemHandler() {
        return this.handler;
    }

    /** Hands one held package to the player, nearest slot first. */
    public boolean takePackage(EntityPlayer player) {
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
            ItemHandlerHelper.giveItemToPlayer(player, stack);
            this.markDirty();
            this.sendData();
            return true;
        }
        return false;
    }

    public void setAddressFilter(String filter) {
        // The wheel is told to forget the old address before it hears the new one.
        if (this.target != null && !this.world.isRemote) {
            this.target.deregister(this);
        }
        this.addressFilter = filter;
        if (this.target != null && !this.world.isRemote) {
            this.target.register(this);
        }
        this.markDirty();
        this.sendData();
    }

    /** A wheel forgets a port it stops hearing from. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote && this.target != null) {
            this.target.register(this);
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.handler);
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Inventory", this.inventory.serializeNBT());
        tag.setString("AddressFilter", this.addressFilter);
        tag.setBoolean("AcceptsPackages", this.acceptsPackages);
        if (this.target != null) {
            tag.setTag("Target", this.target.write());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        this.addressFilter = tag.getString("AddressFilter");
        this.acceptsPackages = !tag.hasKey("AcceptsPackages")
            || tag.getBoolean("AcceptsPackages");
        this.target = tag.hasKey("Target")
            ? PackagePortTarget.read(tag.getCompoundTag("Target")) : null;
    }

    @Override
    public void destroy() {
        if (this.target != null && !this.world.isRemote) {
            this.target.deregister(this);
        }
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inventory);
    }
}

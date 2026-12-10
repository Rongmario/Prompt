/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
import zone.rong.prompt.foundation.item.SmartInventory;

/**
 * Shared base of the postbox and the frogport. It holds packages addressed to it and hands them
 * on to whatever the subclass points at.
 *
 * <p>Create routes packages over chain conveyors with a registry of target types, and lets a
 * player pick the port's target with a screen. Prompt has no chain conveyor, so a port takes
 * packages through its item handler and a frogport serves the inventory it was placed against.
 * See {@code docs/divergences.md}.
 */
public abstract class PackagePortBlockEntity extends SmartBlockEntity {

    public static final int SLOTS = 18;

    public String addressFilter = "";

    public boolean acceptsPackages = true;

    public SmartInventory inventory;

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

    public boolean acceptsPackage(ItemStack stack) {
        return this.acceptsPackages && PackageItem.isPackage(stack)
            && (this.addressFilter.isEmpty()
            || PackageItem.matchAddress(stack, this.addressFilter));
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
        this.addressFilter = filter;
        this.markDirty();
        this.sendData();
    }

    /** Where the port passes a package on to, or null when it only stores them. */
    @Nullable
    protected IItemHandler getExportTarget() {
        return null;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        IItemHandler target = this.getExportTarget();
        if (target == null) {
            return;
        }
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remainder = ItemHandlerHelper.insertItem(target, stack.copy(), false);
            if (remainder.getCount() != stack.getCount()) {
                this.inventory.setStackInSlot(slot, remainder);
                this.markDirty();
                this.sendData();
            }
            return;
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
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        this.addressFilter = tag.getString("AddressFilter");
        this.acceptsPackages = !tag.hasKey("AcceptsPackages")
            || tag.getBoolean("AcceptsPackages");
    }

    @Override
    public void remove() {
        super.remove();
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(this.world,
                    this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, stack);
            }
        }
    }
}

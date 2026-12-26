/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import java.util.ArrayList;
import net.minecraft.item.Item;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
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

    /** How many players have the screen open. The client only learns whether any do. */
    private int open;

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

    /**
     * A click opens the screen, or writes the address down on a clipboard.
     *
     * @return false for a sneaking player, whose click belongs to the held item
     */
    public boolean use(EntityPlayer player) {
        if (player.isSneaking() || player instanceof FakePlayer) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItemMainhand();
        if (held.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())) {
            this.addAddressTo(player, held);
        } else {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.PACKAGE_PORT, this.world,
                this.pos.getX(), this.pos.getY(), this.pos.getZ());
        }
        return true;
    }

    private void addAddressTo(EntityPlayer player, ItemStack clipboard) {
        if (this.addressFilter.trim().isEmpty()) {
            return;
        }
        String line = "#" + this.addressFilter;
        List<List<ClipboardEntry>> pages = ClipboardEntry.readPages(clipboard);
        List<ClipboardEntry> free = null;
        for (List<ClipboardEntry> page : pages) {
            if (page.stream().anyMatch(entry -> entry.text.equals(line))) {
                return;
            }
            if (free == null && page.size() <= 11) {
                free = page;
            }
        }
        if (free == null) {
            free = new ArrayList<>();
            pages.add(free);
        }
        free.add(new ClipboardEntry(false, line));
        if (!clipboard.hasTagCompound()) {
            clipboard.setTagCompound(new NBTTagCompound());
        }
        ClipboardEntry.writePages(clipboard.getTagCompound(), pages);
        PromptLang.translate("clipboard.address_added", this.addressFilter).sendStatus(player);
    }

    /** Takes what the screen was left with. */
    public void configure(String address, boolean accepts) {
        if (address.equals(this.addressFilter) && accepts == this.acceptsPackages) {
            return;
        }
        // The wheel is told to forget the old address before it hears the new one.
        if (this.target != null && !this.world.isRemote) {
            this.target.deregister(this);
        }
        this.addressFilter = address;
        this.acceptsPackages = accepts;
        if (this.target != null && !this.world.isRemote) {
            this.target.register(this);
        }
        this.notifyUpdate();
    }

    public void setAddressFilter(String filter) {
        this.configure(filter, this.acceptsPackages);
    }

    public boolean isOpen() {
        return this.open > 0;
    }

    void startOpen() {
        if (this.open++ == 0) {
            this.onOpenChange(true);
            this.sendData();
        }
    }

    void stopOpen() {
        if (--this.open == 0) {
            this.onOpenChange(false);
            this.sendData();
        }
    }

    protected void onOpenChange(boolean opened) {}

    public int getComparatorOutput() {
        return ItemHandlerHelper.calcRedstoneFromInventory(this.inventory);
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
        if (clientPacket) {
            tag.setBoolean("Open", this.open > 0);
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
        if (clientPacket) {
            this.open = tag.getBoolean("Open") ? 1 : 0;
        }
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

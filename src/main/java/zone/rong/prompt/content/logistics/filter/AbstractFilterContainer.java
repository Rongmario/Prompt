/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;

/** The menu of the filter a player is holding. Everything it changes is written to that item. */
public abstract class AbstractFilterContainer extends GhostItemContainer {

    private final EnumHand hand;

    protected AbstractFilterContainer(InventoryPlayer inventory, EnumHand hand, int size) {
        super(inventory.player, size);
        this.hand = hand;
    }

    public static AbstractFilterContainer of(InventoryPlayer inventory, EnumHand hand) {
        ItemStack held = inventory.player.getHeldItem(hand);
        if (held.getItem() instanceof FilterItem item && item.getKind() == FilterItem.Kind.PACKAGE) {
            return new PackageFilterContainer(inventory, hand);
        }
        return held.getItem() instanceof FilterItem item && item.getKind() == FilterItem.Kind.ATTRIBUTE
            ? new AttributeFilterContainer(inventory, hand) : new FilterContainer(inventory, hand);
    }

    public ItemStack filter() {
        return this.player.getHeldItem(this.hand);
    }

    /** Applies one of the screen's buttons. */
    public abstract void configure(FilterScreenPacket.Option option, NBTTagCompound data);

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return FilterItem.isFilter(this.filter());
    }

    /** The open filter stays where it is, so that no other can take its place. */
    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        if (this.hand == EnumHand.MAIN_HAND) {
            int held = player.inventory.currentItem;
            if (clickType == ClickType.SWAP && dragType == held) {
                return ItemStack.EMPTY;
            }
            if (slotId >= 0 && slotId < this.inventorySlots.size()) {
                Slot slot = this.inventorySlots.get(slotId);
                if (slot.inventory == player.inventory && slot.getSlotIndex() == held) {
                    return ItemStack.EMPTY;
                }
            }
        }
        return super.slotClick(slotId, dragType, clickType, player);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.content.logistics.box.PackageItem;

/** The eighteen package slots of a port above the player's inventory. */
public class PackagePortContainer extends Container {

    public final PackagePortBlockEntity port;

    public PackagePortContainer(EntityPlayer player, PackagePortBlockEntity port) {
        this.port = port;
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new SlotItemHandler(port.inventory, row * 9 + column,
                    27 + column * 18, 9 + row * 18) {
                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return PackageItem.isPackage(stack);
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(player.inventory, column + row * 9 + 9,
                    38 + column * 18, 108 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlotToContainer(new Slot(player.inventory, column, 38 + column * 18, 166));
        }
        if (!player.world.isRemote) {
            port.startOpen();
        }
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) {
            this.port.stopOpen();
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack().copy();
        ItemStack moved = stack.copy();
        int slots = this.port.inventory.getSlots();
        if (index < slots ? !this.mergeItemStack(stack, slots, this.inventorySlots.size(), true)
            : !this.mergeItemStack(stack, 0, slots, false)) {
            return ItemStack.EMPTY;
        }
        slot.putStack(stack);
        slot.onSlotChanged();
        return moved;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.port.isInvalid() && player.getDistanceSqToCenter(this.port.getPos()) <= 64;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class SchematicTableContainer extends Container {

    public final SchematicTableBlockEntity table;

    public SchematicTableContainer(EntityPlayer player, SchematicTableBlockEntity table) {
        this.table = table;
        this.addSlotToContainer(new SlotItemHandler(table.inventory, 0, 21, 59));
        this.addSlotToContainer(new SlotItemHandler(table.inventory, 1, 166, 59) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(player.inventory, column + row * 9 + 9,
                    38 + column * 18, 107 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlotToContainer(new Slot(player.inventory, column, 38 + column * 18, 165));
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
        if (index < 2 ? !this.mergeItemStack(stack, 2, this.inventorySlots.size(), true)
            : !SchematicTableBlockEntity.isPaper(stack) || !this.mergeItemStack(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        slot.putStack(stack);
        slot.onSlotChanged();
        return moved;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.table.isInvalid() && player.getDistanceSqToCenter(this.table.getPos()) <= 64;
    }
}

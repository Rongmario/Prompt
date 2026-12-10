/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.item;

import net.minecraft.inventory.InventoryHelper;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.IItemHandlerModifiable;

public final class ItemHelper {

    /**
     * Merges into an existing stack where one will take it, so a saw's results do not need a slot
     * each for every roll.
     */
    public static void addToList(ItemStack stack, List<ItemStack> list) {
        for (ItemStack held : list) {
            if (ItemHandlerHelper.canItemStacksStack(held, stack)
                && held.getCount() + stack.getCount() <= held.getMaxStackSize()) {
                held.grow(stack.getCount());
                return;
            }
        }
        list.add(stack.copy());
    }

    private ItemHelper() {}

    public static void dropContents(World world, BlockPos pos, IItemHandler inventory) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            InventoryHelper.spawnItemStack(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                stack);
        }
        if (inventory instanceof IItemHandlerModifiable modifiable) {
            for (int slot = 0; slot < modifiable.getSlots(); slot++) {
                modifiable.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    /**
     * Whether two stacks are the same item and would still be one stack once combined.
     */
    public static boolean canItemStackAmountsStack(ItemStack first, ItemStack second) {
        if (first.isEmpty() || second.isEmpty()) {
            return true;
        }
        return ItemHandlerHelper.canItemStacksStack(first, second)
            && first.getCount() + second.getCount() <= first.getMaxStackSize();
    }
}

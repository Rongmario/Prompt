/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.item;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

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

    /**
     * Pulls one item type out of an inventory. Stacks are gathered across slots, so a chest
     * holding ten of something in two slots still yields one stack of ten.
     */
    public static ItemStack extract(IItemHandler inventory, Predicate<ItemStack> test,
                                    ExtractionCountMode mode, int amount, boolean simulate) {
        ItemStack extracting = ItemStack.EMPTY;
        int remaining = amount;

        for (int slot = 0; slot < inventory.getSlots() && remaining > 0; slot++) {
            ItemStack inSlot = inventory.getStackInSlot(slot);
            if (inSlot.isEmpty()) {
                continue;
            }
            if (extracting.isEmpty()) {
                if (!test.test(inSlot)) {
                    continue;
                }
            } else if (!ItemHandlerHelper.canItemStacksStack(extracting, inSlot)) {
                continue;
            }
            ItemStack taken = inventory.extractItem(slot, remaining, true);
            if (taken.isEmpty()) {
                continue;
            }
            if (extracting.isEmpty()) {
                extracting = taken.copy();
            } else {
                extracting.grow(taken.getCount());
            }
            remaining -= taken.getCount();
        }

        if (extracting.isEmpty() || mode == ExtractionCountMode.EXACTLY && remaining > 0) {
            return ItemStack.EMPTY;
        }
        if (simulate) {
            return extracting;
        }

        // The simulation above decided what to take, so take exactly that much for real.
        int toTake = extracting.getCount();
        for (int slot = 0; slot < inventory.getSlots() && toTake > 0; slot++) {
            ItemStack inSlot = inventory.getStackInSlot(slot);
            if (inSlot.isEmpty() || !ItemHandlerHelper.canItemStacksStack(extracting, inSlot)) {
                continue;
            }
            toTake -= inventory.extractItem(slot, toTake, false).getCount();
        }
        return extracting;
    }
}

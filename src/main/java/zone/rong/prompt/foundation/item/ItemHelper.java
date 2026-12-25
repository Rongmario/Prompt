/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

import java.util.ArrayList;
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
     * Tops up the stacks already in the list and adds what is left over as a new one, so a
     * machine's results do not need a slot each for every roll. Takes the given stack over.
     */
    public static void addToList(ItemStack stack, List<ItemStack> list) {
        for (ItemStack held : list) {
            if (ItemHandlerHelper.canItemStacksStack(held, stack)) {
                int moved = Math.min(held.getMaxStackSize() - held.getCount(), stack.getCount());
                held.grow(moved);
                stack.shrink(moved);
            }
        }
        if (!stack.isEmpty()) {
            list.add(stack);
        }
    }

    /** What a whole stack turns into when each item in it turns into the given output. */
    public static List<ItemStack> multipliedOutput(ItemStack input, ItemStack output) {
        List<ItemStack> stacks = new ArrayList<>();
        ItemStack result = output.copy();
        result.setCount(input.getCount() * output.getCount());
        while (!result.isEmpty()) {
            stacks.add(result.splitStack(result.getMaxStackSize()));
        }
        return stacks;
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
     * holding ten of something in two slots still yields one stack of ten. The test sees the
     * amount that would leave a slot rather than all the slot holds.
     *
     * <p>Asking for an exact amount moves on to the next item type where the first falls short.
     */
    public static ItemStack extract(IItemHandler inventory, Predicate<ItemStack> test,
                                    ExtractionCountMode mode, int amount, boolean simulate) {
        if (mode == ExtractionCountMode.UPTO) {
            return gather(inventory, test, amount, simulate);
        }
        while (true) {
            ItemStack found = gather(inventory, test, amount, true);
            if (found.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (found.getCount() >= amount) {
                return simulate ? found : gather(inventory, test, amount, false);
            }
            test = test.and(stack -> !ItemHandlerHelper.canItemStacksStack(stack, found));
        }
    }

    private static ItemStack gather(IItemHandler inventory, Predicate<ItemStack> test, int amount,
                                    boolean simulate) {
        ItemStack gathered = ItemStack.EMPTY;
        for (int slot = 0; slot < inventory.getSlots() && gathered.getCount() < amount; slot++) {
            ItemStack taken = inventory.extractItem(slot, Math.min(amount - gathered.getCount(),
                inventory.getStackInSlot(slot).getMaxStackSize()), true);
            if (taken.isEmpty() || !test.test(taken) || !canItemStackAmountsStack(gathered, taken)) {
                continue;
            }
            if (gathered.isEmpty()) {
                gathered = taken.copy();
            } else {
                gathered.grow(taken.getCount());
            }
            if (!simulate) {
                inventory.extractItem(slot, taken.getCount(), false);
            }
        }
        return gathered;
    }
}

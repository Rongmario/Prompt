/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packager.unpacking;

import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.packager.unpacking.UnpackingHandler;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;

public final class AllUnpackingHandlers {

    public static final UnpackingHandler DEFAULT =
        (world, pos, state, side, items, context, simulate) -> {
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity == null) {
                return false;
            }
            IItemHandler target = blockEntity
                .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
            if (target == null || !hasRoomFor(target, items)) {
                return false;
            }
            if (!simulate) {
                items.forEach(stack ->
                    ItemHandlerHelper.insertItemStacked(target, stack.copy(), false));
            }
            return true;
        };

    /** A basin takes one item in several slots when it comes out of a box. */
    private static final UnpackingHandler BASIN =
        (world, pos, state, side, items, context, simulate) -> {
            if (!(world.getTileEntity(pos) instanceof BasinBlockEntity basin)) {
                return false;
            }
            basin.getInputInventory().packagerMode = true;
            try {
                return DEFAULT.unpack(world, pos, state, side, items, context, simulate);
            } finally {
                basin.getInputInventory().packagerMode = false;
            }
        };

    /** Lays a box ordered for one recipe out across the crafter grid in the shape of the recipe. */
    private static final UnpackingHandler CRAFTER =
        (world, pos, state, side, items, context, simulate) -> {
            if (!PackageOrderWithCrafts.hasCraftingInformation(context)) {
                return DEFAULT.unpack(world, pos, state, side, items, null, simulate);
            }
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity == null) {
                return false;
            }
            IItemHandler grid = blockEntity
                .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
            if (grid == null) {
                return false;
            }
            List<BigItemStack> pattern = context.craftingInformation();
            for (int slot = 0; slot < Math.min(grid.getSlots(), pattern.size()); slot++) {
                ItemStack wanted = pattern.get(slot).stack;
                if (wanted.isEmpty() || !grid.getStackInSlot(slot).isEmpty()) {
                    continue;
                }
                for (ItemStack stack : items) {
                    if (ItemHandlerHelper.canItemStacksStack(stack, wanted) && grid.insertItem(slot,
                        ItemHandlerHelper.copyStackWithSize(stack, 1), simulate).isEmpty()) {
                        stack.shrink(1);
                        break;
                    }
                }
            }
            if (!items.stream().allMatch(ItemStack::isEmpty)) {
                return false;
            }
            if (!simulate && blockEntity instanceof MechanicalCrafterBlockEntity crafter) {
                crafter.checkCompletedRecipe(true);
            }
            return true;
        };

    private AllUnpackingHandlers() {}

    public static void register() {
        UnpackingHandler.REGISTRY.put(AllBlocks.BASIN.get(), BASIN);
        UnpackingHandler.REGISTRY.put(AllBlocks.MECHANICAL_CRAFTER.get(), CRAFTER);
    }

    /**
     * Whether every stack fits at once. Simulating each stack alone would promise the same free
     * slot to several of them.
     */
    private static boolean hasRoomFor(IItemHandler target, List<ItemStack> items) {
        ItemStack[] remaining = items.toArray(ItemStack[]::new);
        for (int slot = 0; slot < target.getSlots(); slot++) {
            ItemStack inSlot = target.getStackInSlot(slot);
            int count = inSlot.getCount();

            for (int index = 0; index < remaining.length; index++) {
                ItemStack toInsert = remaining[index];
                if (toInsert.isEmpty()
                    || !inSlot.isEmpty() && !ItemHandlerHelper.canItemStacksStack(toInsert, inSlot)) {
                    continue;
                }
                int accepted = toInsert.getCount()
                    - target.insertItem(slot, toInsert.copy(), true).getCount();
                int limit = Math.min(toInsert.getMaxStackSize(), target.getSlotLimit(slot));
                int added = Math.min(accepted, limit - count);
                if (added <= 0) {
                    continue;
                }
                if (inSlot.isEmpty()) {
                    inSlot = toInsert;
                }
                count += added;
                remaining[index] =
                    ItemHandlerHelper.copyStackWithSize(toInsert, toInsert.getCount() - added);
            }
        }
        for (ItemStack stack : remaining) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }
}

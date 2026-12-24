/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.basin;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.processing.recipe.FluidIngredient;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;

/**
 * Runs a recipe against a basin's contents.
 *
 * <p>Two passes. The first only looks, so a recipe that cannot be completed takes nothing, and the
 * second takes the ingredients and offers the results. A recipe is only applied when the basin can
 * hold everything it produces.
 */
public final class BasinRecipe {

    private BasinRecipe() {}

    public static boolean match(BasinBlockEntity basin, ProcessingRecipe recipe) {
        return run(basin, recipe, true);
    }

    public static boolean apply(BasinBlockEntity basin, ProcessingRecipe recipe) {
        return run(basin, recipe, false);
    }

    /** A basin is heated by a blaze burner under it that does more than smoulder. */
    private static boolean isHeated(BasinBlockEntity basin) {
        IBlockState below = basin.getWorld().getBlockState(basin.getPos().down());
        return below.getBlock() instanceof BlazeBurnerBlock
            && below.getValue(BlazeBurnerBlock.HEAT_LEVEL).isAtLeast(HeatLevel.FADING);
    }

    private static boolean run(BasinBlockEntity basin, ProcessingRecipe recipe, boolean test) {
        if (recipe.requiresHeat() && !isHeated(basin)) {
            return false;
        }

        IItemHandler items = basin.getInputInventory();
        CombinedTankWrapper fluids = basin.getInputFluidTanks();

        List<ItemStack> outputItems = new ArrayList<>();
        List<FluidStack> outputFluids = new ArrayList<>();

        for (boolean simulate : new boolean[] { true, false }) {
            int[] takenFromSlot = new int[items.getSlots()];
            int[] takenFromTank = new int[fluids.getTanks()];

            if (!takeItems(recipe, items, takenFromSlot, simulate)) {
                return false;
            }
            if (!takeFluids(recipe, fluids, takenFromTank, simulate)) {
                return false;
            }

            if (simulate) {
                outputItems.addAll(recipe.rollResults(basin.getWorld().rand));
                for (FluidStack result : recipe.getFluidResults()) {
                    outputFluids.add(result.copy());
                }
            }

            if (!basin.acceptOutputs(outputItems, outputFluids, simulate)) {
                return false;
            }

            if (test) {
                return true;
            }
        }

        return true;
    }

    /**
     * Create lists an ingredient once per item wanted. Prompt reads the stack's count instead, and
     * spreads the take over as many slots as it needs. The simulated pass cannot extract, so it
     * counts what it has already claimed from every slot.
     */
    private static boolean takeItems(ProcessingRecipe recipe, IItemHandler items, int[] takenFromSlot,
                                     boolean simulate) {
        ingredients:
        for (ItemStack ingredient : recipe.getItemIngredients()) {
            int required = ingredient.getCount();

            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack held = items.getStackInSlot(slot);
                if (!ProcessingRecipe.matches(ingredient, held)) {
                    continue;
                }
                int available = held.getCount() - (simulate ? takenFromSlot[slot] : 0);
                if (available <= 0) {
                    continue;
                }
                int taken = Math.min(required, available);
                if (!simulate) {
                    items.extractItem(slot, taken, false);
                }
                takenFromSlot[slot] += taken;
                required -= taken;
                if (required == 0) {
                    continue ingredients;
                }
            }
            return false;
        }
        return true;
    }

    private static boolean takeFluids(ProcessingRecipe recipe, CombinedTankWrapper fluids,
                                      int[] takenFromTank, boolean simulate) {
        ingredients:
        for (FluidIngredient ingredient : recipe.getFluidIngredients()) {
            int required = ingredient.amount();

            for (int tank = 0; tank < fluids.getTanks(); tank++) {
                FluidStack held = fluids.getFluidInTank(tank);
                if (held == null || !ingredient.test(held)) {
                    continue;
                }
                int available = held.amount - (simulate ? takenFromTank[tank] : 0);
                if (available <= 0) {
                    continue;
                }
                int taken = Math.min(required, available);
                if (!simulate) {
                    fluids.getTank(tank).drain(taken, true);
                }
                takenFromTank[tank] += taken;
                required -= taken;
                if (required == 0) {
                    continue ingredients;
                }
            }
            return false;
        }
        return true;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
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
        return passes(basin.getFiltering(), recipe) && run(basin, recipe, true);
    }

    public static boolean apply(BasinBlockEntity basin, ProcessingRecipe recipe) {
        return run(basin, recipe, false);
    }

    /** The filter picks a recipe by its first item result, or by what a bucket of its filter holds. */
    private static boolean passes(FilteringBehaviour filtering, ProcessingRecipe recipe) {
        if (filtering.isEmpty()) {
            return true;
        }
        if (!recipe.getResults().isEmpty()) {
            return filtering.test(recipe.getResults().get(0).stack());
        }
        FluidStack wanted = FluidUtil.getFluidContained(filtering.getFilter());
        return wanted != null && !recipe.getFluidResults().isEmpty()
            && wanted.getFluid() == recipe.getFluidResults().get(0).getFluid();
    }

    private static HeatLevel heatUnder(BasinBlockEntity basin) {
        IBlockState below = basin.getWorld().getBlockState(basin.getPos().down());
        return below.getBlock() instanceof BlazeBurnerBlock
            ? below.getValue(BlazeBurnerBlock.HEAT_LEVEL) : HeatLevel.NONE;
    }

    private static boolean run(BasinBlockEntity basin, ProcessingRecipe recipe, boolean test) {
        if (!recipe.getRequiredHeat().testBlazeBurner(heatUnder(basin))) {
            return false;
        }

        IItemHandler items = basin.getInputInventory();
        CombinedTankWrapper fluids = basin.getRecipeFluidTanks();

        List<ItemStack> outputItems = new ArrayList<>();
        List<FluidStack> outputFluids = new ArrayList<>();

        for (boolean simulate : new boolean[] { true, false }) {
            int[] takenFromSlot = new int[items.getSlots()];
            int[] takenFromTank = new int[fluids.getTanks()];

            if (!takeItems(recipe, items, takenFromSlot, outputItems, simulate)) {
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
     * Each ingredient takes one item. The simulated pass cannot extract, so it counts what it has
     * already claimed from every slot, and adds the empty buckets and the like to the results.
     */
    private static boolean takeItems(ProcessingRecipe recipe, IItemHandler items, int[] takenFromSlot,
                                     List<ItemStack> outputItems, boolean simulate) {
        ingredients:
        for (Ingredient ingredient : recipe.getItemIngredients()) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack held = items.getStackInSlot(slot);
                if (held.getCount() <= (simulate ? takenFromSlot[slot] : 0) || !ingredient.apply(held)) {
                    continue;
                }
                if (simulate) {
                    ItemStack container =
                        ForgeHooks.getContainerItem(ItemHandlerHelper.copyStackWithSize(held, 1));
                    if (!container.isEmpty()) {
                        outputItems.add(container);
                    }
                } else {
                    items.extractItem(slot, 1, false);
                }
                takenFromSlot[slot]++;
                continue ingredients;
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

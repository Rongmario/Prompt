/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Items and fluids in, a rolled list of items and fluids out, over a number of ticks.
 *
 * <p>Create's own {@code ProcessingRecipe} is a recipe type read from datapacks. This is the same
 * shape held in code, because Prompt has not ported the recipe system. See
 * {@code docs/divergences.md}.
 *
 * <p>The single ingredient machines, the press and the millstone and the crusher, only ever use
 * {@link #matches(ItemStack)}. The basin takes several of each and goes through
 * {@link BasinRecipe}.
 */
public class ProcessingRecipe {

    private final List<ItemStack> itemIngredients;
    private final List<FluidIngredient> fluidIngredients;
    private final List<ProcessingOutput> results;
    private final List<FluidStack> fluidResults;
    private final int duration;
    private final boolean requiresHeat;

    /**
     * One item in, items out. The form every machine but the basin uses.
     */
    public ProcessingRecipe(ItemStack input, int duration, ProcessingOutput... results) {
        this(Collections.singletonList(input), Collections.emptyList(), List.of(results),
            Collections.emptyList(), duration, false);
    }

    public ProcessingRecipe(List<ItemStack> itemIngredients, List<FluidIngredient> fluidIngredients,
                            List<ProcessingOutput> results, List<FluidStack> fluidResults, int duration,
                            boolean requiresHeat) {
        this.itemIngredients = itemIngredients;
        this.fluidIngredients = fluidIngredients;
        this.results = results;
        this.fluidResults = fluidResults;
        this.duration = duration;
        this.requiresHeat = requiresHeat;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Whether a single stack is this recipe's only ingredient.
     */
    public boolean matches(ItemStack stack) {
        if (this.itemIngredients.size() != 1 || !this.fluidIngredients.isEmpty()) {
            return false;
        }
        return matches(this.itemIngredients.get(0), stack);
    }

    public static boolean matches(ItemStack ingredient, ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != ingredient.getItem()) {
            return false;
        }
        return ingredient.getMetadata() == OreDictionary.WILDCARD_VALUE
            || ingredient.getMetadata() == stack.getMetadata();
    }

    public List<ItemStack> getItemIngredients() {
        return this.itemIngredients;
    }

    public List<FluidIngredient> getFluidIngredients() {
        return this.fluidIngredients;
    }

    public List<FluidStack> getFluidResults() {
        return this.fluidResults;
    }

    public int getProcessingDuration() {
        return this.duration;
    }

    public boolean requiresHeat() {
        return this.requiresHeat;
    }

    public List<ItemStack> rollResults(Random random) {
        List<ItemStack> rolled = new ArrayList<>(this.results.size());
        for (ProcessingOutput result : this.results) {
            ItemStack stack = result.roll(random);
            if (!stack.isEmpty()) {
                rolled.add(stack);
            }
        }
        return rolled;
    }

    public static class Builder {

        private final List<ItemStack> itemIngredients = new ArrayList<>();
        private final List<FluidIngredient> fluidIngredients = new ArrayList<>();
        private final List<ProcessingOutput> results = new ArrayList<>();
        private final List<FluidStack> fluidResults = new ArrayList<>();

        private int duration = 100;
        private boolean requiresHeat;

        public Builder require(ItemStack stack) {
            this.itemIngredients.add(stack);
            return this;
        }

        public Builder require(FluidStack stack) {
            this.fluidIngredients.add(new FluidIngredient(stack));
            return this;
        }

        public Builder output(ItemStack stack) {
            return this.output(stack, 1.0F);
        }

        public Builder output(ItemStack stack, float chance) {
            this.results.add(new ProcessingOutput(stack, chance));
            return this;
        }

        public Builder output(FluidStack stack) {
            this.fluidResults.add(stack);
            return this;
        }

        public Builder duration(int ticks) {
            this.duration = ticks;
            return this;
        }

        public Builder requiresHeat() {
            this.requiresHeat = true;
            return this;
        }

        public ProcessingRecipe build() {
            return new ProcessingRecipe(this.itemIngredients, this.fluidIngredients, this.results,
                this.fluidResults, this.duration, this.requiresHeat);
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;

/**
 * Items and fluids in, a rolled list of items and fluids out, over a number of ticks.
 *
 * <p>What a recipe may hold depends on the machine it is for, and {@link ProcessingRecipes} checks
 * that when the recipe is added. An ingredient is listed once per item it takes.
 */
public class ProcessingRecipe {

    private final List<Ingredient> itemIngredients;
    private final List<FluidIngredient> fluidIngredients;
    private final List<ProcessingOutput> results;
    private final List<FluidStack> fluidResults;
    private final int duration;
    private final HeatCondition requiredHeat;
    private final boolean keepHeldItem;

    @Nullable ResourceLocation id;

    /**
     * One item in, items out. The form every machine but the basin uses.
     */
    public ProcessingRecipe(ItemStack input, int duration, ProcessingOutput... results) {
        this(builder().require(input).output(results).duration(duration));
    }

    protected ProcessingRecipe(Builder builder) {
        this.itemIngredients = List.copyOf(builder.itemIngredients);
        this.fluidIngredients = List.copyOf(builder.fluidIngredients);
        this.results = List.copyOf(builder.results);
        this.fluidResults = List.copyOf(builder.fluidResults);
        this.duration = builder.duration;
        this.requiredHeat = builder.requiredHeat;
        this.keepHeldItem = builder.keepHeldItem;
    }

    protected ProcessingRecipe(ProcessingRecipe other) {
        this.itemIngredients = other.itemIngredients;
        this.fluidIngredients = other.fluidIngredients;
        this.results = other.results;
        this.fluidResults = other.fluidResults;
        this.duration = other.duration;
        this.requiredHeat = other.requiredHeat;
        this.keepHeldItem = other.keepHeldItem;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The name it was added under, or null when no machine has it. */
    public @Nullable ResourceLocation getId() {
        return this.id;
    }

    /**
     * Whether the stack is the item this recipe works on, which is always the first ingredient.
     */
    public boolean matches(ItemStack stack) {
        return !stack.isEmpty() && !this.itemIngredients.isEmpty()
            && this.itemIngredients.get(0).apply(stack);
    }

    public List<Ingredient> getItemIngredients() {
        return this.itemIngredients;
    }

    public List<FluidIngredient> getFluidIngredients() {
        return this.fluidIngredients;
    }

    public List<ProcessingOutput> getResults() {
        return this.results;
    }

    public List<FluidStack> getFluidResults() {
        return this.fluidResults;
    }

    public int getProcessingDuration() {
        return this.duration;
    }

    public HeatCondition getRequiredHeat() {
        return this.requiredHeat;
    }

    /** Whether applying the second ingredient to the first leaves it in hand. */
    public boolean shouldKeepHeldItem() {
        return this.keepHeldItem;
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

        private final List<Ingredient> itemIngredients = new ArrayList<>();
        private final List<FluidIngredient> fluidIngredients = new ArrayList<>();
        private final List<ProcessingOutput> results = new ArrayList<>();
        private final List<FluidStack> fluidResults = new ArrayList<>();

        private int duration;
        private HeatCondition requiredHeat = HeatCondition.NONE;
        private boolean keepHeldItem;

        /** Asks for as many of the item as the stack holds, and ignores the stack's own data. */
        public Builder require(ItemStack stack) {
            Ingredient ingredient = Ingredient.fromStacks(stack);
            for (int item = 0; item < stack.getCount(); item++) {
                this.require(ingredient);
            }
            return this;
        }

        public Builder require(Ingredient ingredient) {
            this.itemIngredients.add(ingredient);
            return this;
        }

        public Builder require(FluidStack stack) {
            return this.require(new FluidIngredient(stack));
        }

        public Builder require(FluidIngredient ingredient) {
            this.fluidIngredients.add(ingredient);
            return this;
        }

        public Builder output(ItemStack stack) {
            return this.output(stack, 1.0F);
        }

        public Builder output(ItemStack stack, float chance) {
            return this.output(new ProcessingOutput(stack, chance));
        }

        public Builder output(ProcessingOutput... outputs) {
            this.results.addAll(List.of(outputs));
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
            return this.requiresHeat(HeatCondition.HEATED);
        }

        public Builder requiresHeat(HeatCondition condition) {
            this.requiredHeat = condition;
            return this;
        }

        public Builder toolNotConsumed() {
            this.keepHeldItem = true;
            return this;
        }

        public ProcessingRecipe build() {
            return new ProcessingRecipe(this);
        }
    }
}

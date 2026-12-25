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
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/**
 * An item taken through the same steps a number of times, one machine after another.
 *
 * <p>It turns into the transitional item on the way. The chances of the results are weights, and
 * finishing the last step gives exactly one of them.
 */
public final class SequencedAssemblyRecipe extends ProcessingRecipe {

    private static final String TAG = "SequencedAssembly";

    /** One pass through a machine, with the type that says which machine. */
    public record Step(ProcessingRecipes type, ProcessingRecipe recipe) {}

    private final ItemStack transitionalItem;
    private final List<Step> sequence;
    private final int loops;

    public SequencedAssemblyRecipe(Ingredient ingredient, ItemStack transitionalItem,
                                   List<Step> sequence, int loops, List<ProcessingOutput> results) {
        super(builder().require(ingredient).output(results.toArray(ProcessingOutput[]::new)));
        this.transitionalItem = transitionalItem;
        this.sequence = List.copyOf(sequence);
        this.loops = loops;
    }

    public ItemStack getTransitionalItem() {
        return this.transitionalItem;
    }

    public List<Step> getSequence() {
        return this.sequence;
    }

    public int getLoops() {
        return this.loops;
    }

    /** How far along the item is, from 0 to 1. */
    public static float getProgress(ItemStack stack) {
        NBTTagCompound progress = stack.getSubCompound(TAG);
        return progress == null ? 0 : progress.getFloat("Progress");
    }

    public static int getStep(ItemStack stack) {
        NBTTagCompound progress = stack.getSubCompound(TAG);
        return progress == null ? 0 : progress.getInteger("Step");
    }

    /** The recipe the item is in the middle of, or null when it is in none. */
    public static @Nullable SequencedAssemblyRecipe inProgress(ItemStack stack) {
        NBTTagCompound progress = stack.getSubCompound(TAG);
        return progress != null
            && ProcessingRecipes.get(new ResourceLocation(progress.getString("Id")))
                instanceof SequencedAssemblyRecipe recipe ? recipe : null;
    }

    /** The steps the item is waiting for that are done by the given machine. */
    static List<ProcessingRecipe> nextSteps(ProcessingRecipes machine, ItemStack input) {
        List<ProcessingRecipe> found = new ArrayList<>();
        for (ProcessingRecipe recipe : ProcessingRecipes.SEQUENCED_ASSEMBLY.all()) {
            SequencedAssemblyRecipe assembly = (SequencedAssemblyRecipe) recipe;
            if (!assembly.matches(input)) {
                continue;
            }
            Step step = assembly.sequence.get(getStep(input) % assembly.sequence.size());
            if (step.type() == machine) {
                found.add(new PendingStep(assembly, step.recipe(), input));
            }
        }
        return found;
    }

    /** An item that has started stays with its own recipe. */
    @Override
    public boolean matches(ItemStack stack) {
        return stack.getSubCompound(TAG) == null ? super.matches(stack)
            : stack.getItem() == this.transitionalItem.getItem() && inProgress(stack) == this;
    }

    private List<ItemStack> advance(ItemStack input, Random random) {
        int done = getStep(input) + 1;
        int total = this.sequence.size() * this.loops;
        if (done >= total) {
            return this.rollResults(random);
        }
        ItemStack advanced = this.transitionalItem.copy();
        NBTTagCompound progress = advanced.getOrCreateSubCompound(TAG);
        progress.setString("Id", this.id.toString());
        progress.setInteger("Step", done);
        progress.setFloat("Progress", (float) done / total);
        return List.of(advanced);
    }

    /** One step as its machine sees it. The outcome is the same item one step further. */
    private static final class PendingStep extends ProcessingRecipe {

        private final SequencedAssemblyRecipe assembly;
        private final ItemStack input;

        private PendingStep(SequencedAssemblyRecipe assembly, ProcessingRecipe step, ItemStack input) {
            super(step);
            this.assembly = assembly;
            this.input = input.copy();
            this.id = assembly.id;
        }

        @Override
        public List<ItemStack> rollResults(Random random) {
            return this.assembly.advance(this.input, random);
        }
    }

    @Override
    public List<ItemStack> rollResults(Random random) {
        float total = 0;
        for (ProcessingOutput result : this.getResults()) {
            total += result.chance();
        }
        float number = random.nextFloat() * total;
        for (ProcessingOutput result : this.getResults()) {
            number -= result.chance();
            if (number < 0) {
                return List.of(result.stack().copy());
            }
        }
        return List.of();
    }
}

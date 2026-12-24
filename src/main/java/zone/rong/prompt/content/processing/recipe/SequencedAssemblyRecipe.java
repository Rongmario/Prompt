/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

/**
 * An item taken through the same steps a number of times, one machine after another.
 *
 * <p>It turns into the transitional item on the way. The chances of the results are weights, and
 * finishing the last step gives exactly one of them.
 */
public final class SequencedAssemblyRecipe extends ProcessingRecipe {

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

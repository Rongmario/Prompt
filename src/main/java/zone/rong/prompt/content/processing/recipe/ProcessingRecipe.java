/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One item in, a rolled list of items out, over a number of ticks.
 *
 * <p>Create's own {@code ProcessingRecipe} is a recipe type read from datapacks. This is the same
 * shape held in code, because Prompt has not ported the recipe system. See
 * {@code docs/divergences.md}.
 */
public class ProcessingRecipe {

    private final ItemStack input;
    private final List<ProcessingOutput> results;
    private final int duration;

    public ProcessingRecipe(ItemStack input, int duration, ProcessingOutput... results) {
        this.input = input;
        this.duration = duration;
        this.results = Arrays.asList(results);
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != this.input.getItem()) {
            return false;
        }
        return this.input.getMetadata() == OreDictionary.WILDCARD_VALUE
            || this.input.getMetadata() == stack.getMetadata();
    }

    public int getProcessingDuration() {
        return this.duration;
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
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.Random;

import net.minecraft.item.ItemStack;

/**
 * One result of a processing recipe. Every item in the stack has the same chance to appear, and
 * each is rolled on its own.
 */
public record ProcessingOutput(ItemStack stack, float chance) {

    public ProcessingOutput(ItemStack stack) {
        this(stack, 1.0F);
    }

    public ItemStack roll(Random random) {
        ItemStack rolled = this.stack.copy();
        if (this.chance < 1.0F) {
            for (int item = 0; item < this.stack.getCount(); item++) {
                if (random.nextFloat() > this.chance) {
                    rolled.shrink(1);
                }
            }
        }
        return rolled;
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.Random;

import net.minecraft.item.ItemStack;

/**
 * One result of a processing recipe, with the chance it appears at all.
 *
 * <p>A chance above one means the stack is guaranteed and the remainder is rolled again, which is
 * how Create writes an output of 1.5 on average.
 */
public record ProcessingOutput(ItemStack stack, float chance) {

    public ProcessingOutput(ItemStack stack) {
        this(stack, 1.0F);
    }

    public ItemStack roll(Random random) {
        if (this.chance >= 1.0F) {
            return this.stack.copy();
        }
        return random.nextFloat() < this.chance ? this.stack.copy() : ItemStack.EMPTY;
    }
}

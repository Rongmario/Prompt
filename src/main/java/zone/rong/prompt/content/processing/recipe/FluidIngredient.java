/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;

/**
 * A fluid a recipe needs, and how much of it.
 */
public record FluidIngredient(FluidStack stack) {

    public int amount() {
        return this.stack.amount;
    }

    public boolean test(@Nullable FluidStack available) {
        return available != null && available.isFluidEqual(this.stack);
    }
}

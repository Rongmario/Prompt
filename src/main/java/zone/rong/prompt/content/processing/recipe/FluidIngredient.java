/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/**
 * A fluid a recipe needs, and how much of it.
 *
 * <p>Any of the named fluids will do, which stands in for Create's fluid tags. A fluid may carry
 * more data than {@code nbt} asks for, and without {@code nbt} its data does not matter.
 */
public record FluidIngredient(List<String> fluids, int amount, @Nullable NBTTagCompound nbt) {

    public FluidIngredient(FluidStack stack) {
        this(List.of(FluidRegistry.getFluidName(stack)), stack.amount, stack.tag);
    }

    public boolean test(@Nullable FluidStack available) {
        return available != null && this.fluids.contains(FluidRegistry.getFluidName(available))
            && NBTUtil.areNBTEquals(this.nbt, available.tag, true);
    }
}

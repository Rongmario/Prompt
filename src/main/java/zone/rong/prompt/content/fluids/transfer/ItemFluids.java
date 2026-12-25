/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.transfer;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;

/**
 * How one item gives up its fluid or takes one. Recipes and potions come before what the item says
 * it can do through Forge.
 */
public final class ItemFluids {

    public static final int BOTTLE = 250;

    /** More than any one item takes, for asking how much it would. */
    private static final int PLENTY = 64_000;

    private ItemFluids() {}

    public record Emptied(FluidStack fluid, ItemStack container) {}

    /** What one of the items pours out and leaves behind, or null when it holds nothing. */
    public static @Nullable Emptied empty(ItemStack stack, Random random) {
        if (stack.isEmpty()) {
            return null;
        }
        ItemStack one = ItemHandlerHelper.copyStackWithSize(stack, 1);
        if (PotionFluid.isPotion(one)) {
            return new Emptied(PotionFluid.of(one, BOTTLE), new ItemStack(Items.GLASS_BOTTLE));
        }
        ProcessingRecipe recipe = ProcessingRecipes.EMPTYING.find(one);
        if (recipe != null) {
            List<ItemStack> results = recipe.rollResults(random);
            return new Emptied(recipe.getFluidResults().get(0).copy(),
                results.isEmpty() ? ItemStack.EMPTY : results.get(0));
        }
        IFluidHandlerItem handler = FluidUtil.getFluidHandler(one);
        if (handler == null) {
            return null;
        }
        FluidStack drained = handler.drain(1000, true);
        return drained == null || drained.amount <= 0 ? null : new Emptied(drained, handler.getContainer());
    }

    /** Whether any fluid at all could go into the item. */
    public static boolean canFill(ItemStack stack) {
        return stack.getItem() == Items.GLASS_BOTTLE || ProcessingRecipes.FILLING.find(stack) != null
            || FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(stack, 1)) != null;
    }

    /** How much of this fluid one of the items takes, or 0 when it takes none. */
    public static int requiredAmount(ItemStack stack, FluidStack available, Random random) {
        FluidTank plenty = new FluidTank(new FluidStack(available, PLENTY), PLENTY);
        return fill(stack, plenty, random).isEmpty() ? 0 : PLENTY - plenty.getFluidAmount();
    }

    /** Pours into one of the items out of the source. Empty when it takes none of the fluid. */
    public static ItemStack fill(ItemStack stack, IFluidHandler source, Random random) {
        ItemStack one = ItemHandlerHelper.copyStackWithSize(stack, 1);
        FluidStack held = source.drain(PLENTY, false);
        if (held == null) {
            return ItemStack.EMPTY;
        }
        for (ProcessingRecipe recipe : ProcessingRecipes.FILLING.findAll(one)) {
            if (!recipe.getFluidIngredients().get(0).test(held)) {
                continue;
            }
            int amount = recipe.getFluidIngredients().get(0).amount();
            if (held.amount < amount) {
                return ItemStack.EMPTY;
            }
            source.drain(amount, true);
            List<ItemStack> results = recipe.rollResults(random);
            return results.isEmpty() ? ItemStack.EMPTY : results.get(0);
        }
        if (one.getItem() == Items.GLASS_BOTTLE && held.getFluid() == AllFluids.POTION) {
            if (held.amount < BOTTLE) {
                return ItemStack.EMPTY;
            }
            source.drain(BOTTLE, true);
            return PotionFluid.bottled(held);
        }
        return fillContainer(one, source);
    }

    /** Pours into one of the items by what it says it can hold. Empty when it takes none. */
    public static ItemStack fillContainer(ItemStack stack, IFluidHandler source) {
        ItemStack one = ItemHandlerHelper.copyStackWithSize(stack, 1);
        FluidActionResult filled = FluidBucketItem.tryFill(one, source);
        if (!filled.isSuccess()) {
            filled = FluidUtil.tryFillContainer(one, source, PLENTY, null, true);
        }
        return filled.getResult();
    }
}

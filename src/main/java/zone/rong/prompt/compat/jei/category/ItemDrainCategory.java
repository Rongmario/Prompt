/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.ingredients.IIngredientRegistry;
import mezz.jei.api.ingredients.VanillaTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class ItemDrainCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public ItemDrainCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "draining", 177, 50, icon);
    }

    /** The emptying recipes, and every container that leaves an empty one behind. */
    public static List<ProcessingRecipe> recipes(IIngredientRegistry ingredients) {
        List<ProcessingRecipe> recipes = new ArrayList<>(ProcessingRecipes.EMPTYING.all());
        for (ItemStack stack : ingredients.getAllIngredients(VanillaTypes.ITEM)) {
            if (FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(stack, 1)) == null) {
                continue;
            }
            FluidTank tank = new FluidTank(ItemDrainBlockEntity.CAPACITY);
            FluidActionResult emptied = FluidUtil.tryEmptyContainer(stack, tank,
                ItemDrainBlockEntity.CAPACITY, null, true);
            if (emptied.isSuccess() && !emptied.getResult().isEmpty()) {
                recipes.add(ProcessingRecipe.builder().require(stack).output(emptied.getResult())
                    .output(tank.getFluid()).build());
            }
        }
        return recipes;
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 8, recipe.getItemIngredients().get(0));
        slots.fluidOutput(132, 8, recipe.getFluidResults().get(0));
        slots.outputPairs(132, 27, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(62, 37);
        AllGuiTextures.JEI_DOWN_ARROW.render(73, 4);
        AnimatedMachines.itemDrain(75, 40, recipe.getFluidResults().get(0));
    }
}

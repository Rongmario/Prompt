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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class SpoutCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public SpoutCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "spout_filling", 177, 70, icon);
    }

    /** The filling recipes, and every container with every fluid that a spout can pour into it. */
    public static List<ProcessingRecipe> recipes(IIngredientRegistry ingredients) {
        List<ProcessingRecipe> recipes = new ArrayList<>(ProcessingRecipes.FILLING.all());
        for (ItemStack stack : ingredients.getAllIngredients(VanillaTypes.ITEM)) {
            if (FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(stack, 1)) == null) {
                continue;
            }
            for (FluidStack fluid : ingredients.getAllIngredients(VanillaTypes.FLUID)) {
                FluidTank tank = new FluidTank(new FluidStack(fluid, SpoutBlockEntity.CAPACITY),
                    SpoutBlockEntity.CAPACITY);
                ItemStack filled = ItemFluids.fillContainer(stack, tank);
                if (!filled.isEmpty()) {
                    recipes.add(ProcessingRecipe.builder().require(stack)
                        .require(new FluidStack(fluid, SpoutBlockEntity.CAPACITY - tank.getFluidAmount()))
                        .output(filled).build());
                }
            }
        }
        return recipes;
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 51, recipe.getItemIngredients().get(0));
        slots.fluidInput(27, 32, recipe.getFluidIngredients().get(0));
        slots.outputPairs(132, 51, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(62, 57);
        AllGuiTextures.JEI_DOWN_ARROW.render(126, 29);
        AnimatedMachines.spout(75, 22, SlotLayout.stacks(recipe.getFluidIngredients().get(0)).get(0), 0);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.item.crafting.Ingredient;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class DeployingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public DeployingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "deploying", 177, 70, icon);
    }

    /** A deployer also does by itself what a hand does with an item or with sandpaper. */
    public static List<ProcessingRecipe> recipes() {
        List<ProcessingRecipe> recipes = new ArrayList<>(ProcessingRecipes.DEPLOYING.all());
        Ingredient sandPaper = Ingredient.fromStacks(AllItems.SAND_PAPER.asStack(),
            AllItems.RED_SAND_PAPER.asStack());
        for (ProcessingRecipe polishing : ProcessingRecipes.POLISHING.all()) {
            recipes.add(ProcessingRecipe.builder().require(polishing.getItemIngredients().get(0))
                .require(sandPaper).output(polishing.getResults().toArray(ProcessingOutput[]::new)).build());
        }
        recipes.addAll(ProcessingRecipes.ITEM_APPLICATION.all());
        return recipes;
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 51, recipe.getItemIngredients().get(0));
        slots.input(51, 5, Arrays.asList(recipe.getItemIngredients().get(1).getMatchingStacks()),
            recipe.shouldKeepHeldItem() ? SlotLayout.notConsumed() : null);
        slots.outputPairs(132, 51, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(62, 57);
        AllGuiTextures.JEI_DOWN_ARROW.render(126, recipe.getResults().size() > 2 ? 10 : 29);
        AnimatedMachines.deployer(75, 22, 0);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.Arrays;
import java.util.List;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.oredict.ShapedOreRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class MechanicalCraftingCategory extends PromptRecipeCategory<ShapedOreRecipe> {

    /** The side of the square the grid is centred in, and shrunk into when it is larger. */
    private static final int GRID = 100;

    private static final int SLOT = 19;

    public MechanicalCraftingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "mechanical_crafting", 177, 107, icon);
    }

    private static float scale(ShapedOreRecipe recipe) {
        return Math.min(1, GRID / (float) (SLOT * Math.max(recipe.getRecipeWidth(), recipe.getRecipeHeight())));
    }

    private static int padding(ShapedOreRecipe recipe, int slots) {
        return 3 + GRID / 2 - (int) (scale(recipe) * slots * SLOT / 2);
    }

    @Override
    protected void layout(ShapedOreRecipe recipe, SlotLayout slots) {
        slots.output(134, 81, recipe.getRecipeOutput(), null);
        float scale = scale(recipe);
        int left = padding(recipe, recipe.getRecipeWidth());
        int top = padding(recipe, recipe.getRecipeHeight());
        List<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i) != Ingredient.EMPTY) {
                slots.bareInput((int) (left + 1 + i % recipe.getRecipeWidth() * SLOT * scale),
                    (int) (top + 1 + i / recipe.getRecipeWidth() * SLOT * scale), scale,
                    Arrays.asList(ingredients.get(i).getMatchingStacks()));
            }
        }
    }

    @Override
    protected void draw(ShapedOreRecipe recipe, Minecraft minecraft) {
        float scale = scale(recipe);
        List<Ingredient> ingredients = recipe.getIngredients();
        int crafters = 0;
        GlStateManager.pushMatrix();
        GlStateManager.translate(padding(recipe, recipe.getRecipeWidth()),
            padding(recipe, recipe.getRecipeHeight()), 0);
        GlStateManager.scale(scale, scale, 1);
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i) != Ingredient.EMPTY) {
                AllGuiTextures.JEI_SLOT.render(i % recipe.getRecipeWidth() * SLOT,
                    i / recipe.getRecipeWidth() * SLOT);
                crafters++;
            }
        }
        GlStateManager.popMatrix();

        AllGuiTextures.JEI_DOWN_ARROW.render(128, 59);
        AnimatedMachines.crafter(129, 25);
        minecraft.fontRenderer.drawStringWithShadow(String.valueOf(crafters), 142, 39, 0xFFFFFF);
    }
}

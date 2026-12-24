/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.compat.jei.category;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class SawingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public SawingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "sawing", 177, 70, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(44, 5, recipe.getItemIngredients().get(0));
        slots.outputPairs(118, 48, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_DOWN_ARROW.render(70, 6);
        AllGuiTextures.JEI_SHADOW.render(55, 55);
        AnimatedMachines.saw(72, 42);
    }
}

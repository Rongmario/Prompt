/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class MillingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public MillingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "milling", 177, 53, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(15, 9, recipe.getItemIngredients().get(0));
        slots.outputPairs(recipe.getResults().size() == 1 ? 139 : 133, 27, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_ARROW.render(85, 32);
        AllGuiTextures.JEI_DOWN_ARROW.render(43, 4);
        AnimatedMachines.millstone(48, 27);
    }
}

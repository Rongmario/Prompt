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

public final class PressingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public PressingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "pressing", 177, 70, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 51, recipe.getItemIngredients().get(0));
        for (int i = 0; i < recipe.getResults().size(); i++) {
            slots.output(131 + 19 * i, 50, recipe.getResults().get(i));
        }
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(61, 41);
        AllGuiTextures.JEI_LONG_ARROW.render(52, 54);
        AnimatedMachines.press(71, 22, false, 0);
    }
}

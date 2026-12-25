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

public final class CrushingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public CrushingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "crushing", 177, 100, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(51, 3, recipe.getItemIngredients().get(0));
        int count = recipe.getResults().size();
        int left = 88 - (count * 19 - 1) / 2;
        for (int i = 0; i < count; i++) {
            slots.output(left + i * 19 + 1, 78, recipe.getResults().get(i));
        }
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_DOWN_ARROW.render(72, 7);
        AnimatedMachines.crushingWheels(62, 59);
    }
}

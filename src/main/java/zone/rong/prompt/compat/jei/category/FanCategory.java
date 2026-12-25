/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.List;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** Washing or haunting, by what the fan blows through. */
public final class FanCategory extends PromptRecipeCategory<ProcessingRecipe> {

    private final boolean haunting;

    public FanCategory(IGuiHelper gui, IDrawable icon, boolean haunting) {
        super(gui, haunting ? "fan_haunting" : "fan_washing", 178, 72, icon);
        this.haunting = haunting;
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        List<ProcessingOutput> results = recipe.getResults();
        int shift = shift(recipe);
        slots.input(5 * shift + 21, 48, recipe.getItemIngredients().get(0));
        for (int i = 0; i < results.size(); i++) {
            slots.output(141 + i % 3 * 19 + 9 * shift, 48 - i / 3 * 19 + (results.size() > 9 ? 8 : 0),
                results.get(i));
        }
    }

    /** Moves everything left to make room for up to three columns of results. */
    private static int shift(ProcessingRecipe recipe) {
        return 1 - Math.min(3, recipe.getResults().size());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(46, 29);
        (this.haunting ? AllGuiTextures.JEI_LIGHT : AllGuiTextures.JEI_SHADOW).render(65, 39);
        AllGuiTextures.JEI_LONG_ARROW.render(7 * shift(recipe) + 54, 51);
        if (this.haunting) {
            AnimatedMachines.hauntingFan(56, 33);
        } else {
            AnimatedMachines.washingFan(56, 33);
        }
    }
}

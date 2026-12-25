/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class PolishingCategory extends PromptRecipeCategory<ProcessingRecipe> {

    private final ItemStack sandPaper = AllItems.SAND_PAPER.asStack();

    public PolishingCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "sandpaper_polishing", 177, 55, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 29, recipe.getItemIngredients().get(0));
        slots.outputPairs(132, 29, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(61, 21);
        AllGuiTextures.JEI_LONG_ARROW.render(52, 32);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(72, 0, 0);
        GlStateManager.scale(2, 2, 2);
        minecraft.getRenderItem().renderItemIntoGUI(this.sandPaper, 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
    }
}

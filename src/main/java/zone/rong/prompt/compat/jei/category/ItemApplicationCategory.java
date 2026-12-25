/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.Arrays;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

public final class ItemApplicationCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public ItemApplicationCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "item_application", 177, 60, icon);
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        slots.input(27, 38, recipe.getItemIngredients().get(0));
        slots.input(51, 5, Arrays.asList(recipe.getItemIngredients().get(1).getMatchingStacks()),
            recipe.shouldKeepHeldItem() ? SlotLayout.notConsumed() : null);
        slots.outputPairs(132, 38, recipe.getResults());
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        AllGuiTextures.JEI_SHADOW.render(62, 47);
        AllGuiTextures.JEI_DOWN_ARROW.render(74, 10);
        ItemStack[] blocks = recipe.getItemIngredients().get(0).getMatchingStacks();
        if (blocks.length > 0 && blocks[0].getItem() instanceof ItemBlock item) {
            AnimatedMachines.block(74, 51, item.getBlock()
                .getStateFromMeta(item.getMetadata(blocks[0].getMetadata() & 15)));
        }
    }
}

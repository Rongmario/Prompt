/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.List;

import javax.annotation.Nullable;

import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;

/** Items drawn small enough for a crafting grid of more than five rows. */
record ScaledItemRenderer(float scale) implements IIngredientRenderer<ItemStack> {

    @Override
    public void render(Minecraft minecraft, int xPosition, int yPosition, @Nullable ItemStack ingredient) {
        if (ingredient == null) {
            return;
        }
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(xPosition, yPosition, 0);
        GlStateManager.scale(this.scale, this.scale, this.scale);
        minecraft.getRenderItem().renderItemAndEffectIntoGUI(ingredient, 0, 0);
        minecraft.getRenderItem().renderItemOverlays(minecraft.fontRenderer, ingredient, 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableBlend();
    }

    @Override
    public List<String> getTooltip(Minecraft minecraft, ItemStack ingredient, ITooltipFlag tooltipFlag) {
        List<String> tooltip = ingredient.getTooltip(minecraft.player, tooltipFlag);
        tooltip.set(0, ingredient.getItem().getForgeRarity(ingredient).getColor() + tooltip.get(0));
        return tooltip;
    }
}

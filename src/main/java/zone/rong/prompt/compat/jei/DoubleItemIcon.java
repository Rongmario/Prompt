/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/** The machine, with a smaller item in its corner that tells its categories apart. */
record DoubleItemIcon(ItemStack primary, ItemStack secondary) implements IDrawable {

    @Override
    public int getWidth() {
        return 18;
    }

    @Override
    public int getHeight() {
        return 18;
    }

    @Override
    public void draw(Minecraft minecraft, int xOffset, int yOffset) {
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(xOffset, yOffset, 0);
        minecraft.getRenderItem().renderItemIntoGUI(this.primary, 1, 1);
        GlStateManager.translate(10, 10, 100);
        GlStateManager.scale(0.5F, 0.5F, 0.5F);
        minecraft.getRenderItem().renderItemIntoGUI(this.secondary, 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.AnimationTickHolder;

/** The wand of symmetry, with a lit core and shards that float round it. */
@SideOnly(Side.CLIENT)
public final class SymmetryWandItemRenderer extends CustomItemRenderer {

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        float seconds = (float) AnimationTickHolder.getRenderTime(partialTicks) / 20;
        quads(this.base);
        glow(AllPartialModels.SYMMETRY_CORE.get(), 15);
        glow(AllPartialModels.SYMMETRY_CORE_GLOW.get(), 15);

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, MathHelper.sin(seconds) * 0.05F, 0.5F);
        GlStateManager.rotate(seconds * -10 % 360, 0, 1, 0);
        GlStateManager.translate(-0.5F, 0, -0.5F);
        glow(AllPartialModels.SYMMETRY_BITS.get(), 15);
        GlStateManager.popMatrix();
    }
}

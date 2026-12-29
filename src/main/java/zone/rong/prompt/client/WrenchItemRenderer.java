/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The wrench, whose cog idles round and spins up as a value is scrolled with it. */
@SideOnly(Side.CLIENT)
public final class WrenchItemRenderer extends CustomItemRenderer {

    private static float angle;
    private static float lastAngle;
    private static float spin;

    public static void tick() {
        lastAngle = angle;
        angle += 0.5F + spin;
        spin *= 0.7F;
    }

    /** Flicks the cog round. */
    public static void bump(float force) {
        spin += force;
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        quads(this.base);
        GlStateManager.pushMatrix();
        GlStateManager.translate(9 / 16.0F, 0, 0.5F);
        GlStateManager.rotate(lastAngle + (angle - lastAngle) * partialTicks, 0, 1, 0);
        GlStateManager.translate(-9 / 16.0F, 0, -0.5F);
        quads(AllPartialModels.WRENCH_GEAR.get());
        GlStateManager.popMatrix();
    }
}

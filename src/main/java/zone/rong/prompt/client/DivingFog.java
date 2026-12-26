/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.armor.DivingHelmetItem;

/** A diving helmet sees far through water, and a netherite one a good way through lava. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public final class DivingFog {

    private DivingFog() {}

    @SubscribeEvent
    public static void onFogDensity(EntityViewRenderEvent.FogDensity event) {
        Entity viewer = event.getEntity();
        if (viewer instanceof EntityPlayer player && player.isSpectator()) {
            return;
        }
        Material around = event.getState().getMaterial();
        boolean water = around == Material.WATER;
        if (!water && (around != Material.LAVA
            || !DivingHelmetItem.isFireResistant(DivingHelmetItem.getWornItem(viewer)))) {
            return;
        }
        if (!DivingHelmetItem.isWornBy(viewer)) {
            return;
        }
        GlStateManager.setFog(GlStateManager.FogMode.EXP);
        event.setDensity(water ? 0.016F : 0.1F);
        event.setCanceled(true);
    }
}

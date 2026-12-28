/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StringUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.content.equipment.armor.BacktankItem;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.content.equipment.armor.DivingHelmetItem;
import zone.rong.prompt.foundation.utility.ColorHelper;

/** How long the tanks on a diver's back will last, shown beside the hotbar. */
@SideOnly(Side.CLIENT)
final class RemainingAirOverlay {

    private RemainingAirOverlay() {}

    static void render(ScaledResolution resolution) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (client.gameSettings.hideGUI || player.capabilities.isCreativeMode || player.isSpectator()) {
            return;
        }
        ItemStack helmet = DivingHelmetItem.getWornItem(player);
        if (helmet.isEmpty()) {
            return;
        }
        boolean lava = player.isInLava();
        if (lava ? !DivingHelmetItem.isFireResistant(helmet) : DivingHelmetItem.canBreathe(player)) {
            return;
        }
        List<ItemStack> tanks = BacktankUtil.getAllWithAir(player);
        if (tanks.isEmpty() || lava && !DivingHelmetItem.hasFireResistantTank(tanks)) {
            return;
        }

        int seconds = 0;
        for (ItemStack tank : tanks) {
            seconds += BacktankUtil.getAir(tank);
        }
        ItemStack shown = tanks.get(0);
        int x = resolution.getScaledWidth() / 2 + 90;
        int y = resolution.getScaledHeight() - 53 + (((BacktankItem) shown.getItem()).isFireResistant() ? 9 : 0);
        int color = seconds < 60 && seconds % 2 == 0
            ? ColorHelper.mix(0xFF0000, 0xFFFFFF, Math.max(seconds / 60.0F, 0.25F)) : 0xFFFFFF;

        RenderHelper.enableGUIStandardItemLighting();
        client.getRenderItem().renderItemAndEffectIntoGUI(shown, x, y);
        RenderHelper.disableStandardItemLighting();
        client.fontRenderer.drawStringWithShadow(
            StringUtils.ticksToElapsedTime(Math.max(0, seconds - 1) * 20), x + 16, y + 5, color);
    }
}

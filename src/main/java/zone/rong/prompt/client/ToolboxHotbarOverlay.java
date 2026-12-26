/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** Marks the hotbar slots on loan from a toolbox, and whether it is still in reach. */
@SideOnly(Side.CLIENT)
final class ToolboxHotbarOverlay {

    private ToolboxHotbarOverlay() {}

    static void render(ScaledResolution resolution) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player.isSpectator()) {
            return;
        }
        NBTTagCompound data = ToolboxHandler.data(mc.player);
        int x = resolution.getScaledWidth() / 2 - 90;
        int y = resolution.getScaledHeight() - 23;
        for (int slot = 0; slot < 9; slot++) {
            String key = String.valueOf(slot);
            if (!data.hasKey(key)) {
                continue;
            }
            boolean reached = ToolboxHandler.withinRange(mc.player,
                BlockPos.fromLong(data.getCompoundTag(key).getLong("Pos")));
            boolean held = mc.player.inventory.currentItem == slot;
            AllGuiTextures marker = reached
                ? held ? AllGuiTextures.TOOLBELT_SELECTED_ON : AllGuiTextures.TOOLBELT_HOTBAR_ON
                : held ? AllGuiTextures.TOOLBELT_SELECTED_OFF : AllGuiTextures.TOOLBELT_HOTBAR_OFF;
            GlStateManager.enableBlend();
            GlStateManager.color(1, 1, 1, 1);
            marker.render(x + 20 * slot - (held ? 1 : 0), y + (held ? 1 : 0));
        }
    }
}

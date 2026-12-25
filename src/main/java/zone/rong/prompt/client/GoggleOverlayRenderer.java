/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/**
 * Draws what the block under the crosshair has to say, for a player wearing goggles.
 */
@SideOnly(Side.CLIENT)
public final class GoggleOverlayRenderer {

    private static final int BACKGROUND = 0xCC100010;
    private static final int BORDER = 0xFF5000A0;

    private GoggleOverlayRenderer() {}

    public static void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.gameSettings.hideGUI
            || !GogglesItem.isWearingGoggles(mc.player)) {
            return;
        }

        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }

        TileEntity blockEntity = mc.world.getTileEntity(hit.getBlockPos());
        if (!(blockEntity instanceof IHaveGoggleInformation informer)) {
            return;
        }

        List<String> lines = new ArrayList<>();
        if (!informer.addToGoggleTooltip(lines, mc.player.isSneaking()) || lines.isEmpty()) {
            return;
        }

        draw(mc, lines);
    }

    private static void draw(Minecraft mc, List<String> lines) {
        ScaledResolution resolution = new ScaledResolution(mc);
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, mc.fontRenderer.getStringWidth(line));
        }
        int height = lines.size() * mc.fontRenderer.FONT_HEIGHT + 4;
        int left = resolution.getScaledWidth() / 2 + ClientConfig.OVERLAY_OFFSET_X;
        int top = resolution.getScaledHeight() / 2 - height / 2 + ClientConfig.OVERLAY_OFFSET_Y;

        GlStateManager.disableLighting();
        Gui.drawRect(left - 4, top - 4, left + width + 4, top + height, BACKGROUND);
        Gui.drawRect(left - 4, top - 4, left + width + 4, top - 3, BORDER);
        Gui.drawRect(left - 4, top + height - 1, left + width + 4, top + height, BORDER);

        int y = top;
        for (String line : lines) {
            mc.fontRenderer.drawStringWithShadow(line, left, y, 0xFFFFFF);
            y += mc.fontRenderer.FONT_HEIGHT;
        }
        GlStateManager.enableLighting();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui;

import zone.rong.prompt.foundation.gui.element.BoxElement;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.backport.text.TextColors;

/**
 * Draws components in their exact colours, where vanilla only knows sixteen.
 *
 * <p>An argument inside a translation takes the colour of the translation around it.
 */
@SideOnly(Side.CLIENT)
public final class ComponentRenderer {

    private ComponentRenderer() {}

    /** The colour is for the parts that do not set one. Returns where the text ends. */
    public static int drawString(ITextComponent text, int x, int y, int color, boolean shadow) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int partColor = colorOf(text, color);
        String content = text.getUnformattedComponentText();
        int end = x;
        if (!content.isEmpty()) {
            Style flags = text.getStyle().createDeepCopy().setColor(null);
            String line = flags.getFormattingCode() + content;
            font.drawString(line, x, y, partColor, shadow);
            end += font.getStringWidth(line);
        }
        for (ITextComponent sibling : text.getSiblings()) {
            end = drawString(sibling, end, y, partColor, shadow);
        }
        return end;
    }

    private static int colorOf(ITextComponent text, int inherited) {
        if (text instanceof MutableComponent ours) {
            Integer own = ours.style().rgb();
            return own == null ? inherited : own;
        }

        // A vanilla style answers with its parent's colour, and that one has been rounded.
        TextFormatting named = text.getStyle().getColor();
        return named == null || named == TextColors.nearest(inherited) ? inherited : TextColors.rgbOf(named);
    }

    /** Lays the box out as vanilla does, beside the mouse and inside the screen. */
    public static void drawTooltip(List<? extends ITextComponent> lines, int mouseX, int mouseY,
                                   int screenWidth, int screenHeight) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int width = 0;
        for (ITextComponent line : lines) {
            width = Math.max(width, font.getStringWidth(line.getFormattedText()));
        }

        // The first line stands two pixels clear of the rest.
        int height = lines.size() == 1 ? 8 : lines.size() * 10;
        int left = mouseX + 12;
        if (left + width + 4 > screenWidth) {
            left = Math.max(mouseX - 16 - width, 4);
        }
        int top = Math.max(Math.min(mouseY - 12, screenHeight - height - 4), 4);
        int right = left + width;
        int bottom = top + height;

        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        new BoxElement().at(left - 1, top - 1)
            .withBounds(width + 2, height + 2)
            .withBorderOffset(1)
            .render();
        drawLines(lines, left, top);
        GlStateManager.enableDepth();
    }

    /** Tooltip spacing, where the first line stands two pixels clear of the rest. */
    public static void drawLines(List<? extends ITextComponent> lines, int left, int top) {
        int y = top;
        for (ITextComponent line : lines) {
            drawString(line, left, y, 0xFFFFFF, true);
            y += y == top ? 12 : 10;
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** Drag the sample to where the goggle overlay should stand. */
public class GoggleConfigScreen extends GuiScreen {

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        List<ITextComponent> lines = new ArrayList<>();
        for (int line = 1; line <= 8; line++) {
            TextComponentString text = new TextComponentString("    ");
            text.appendSibling(new TextComponentTranslation(Prompt.ID + ".gui.config.overlay" + line));
            text.getStyle().setColor(line == 2 || line == 5 || line == 6
                ? TextFormatting.GRAY : TextFormatting.WHITE);
            lines.add(text);
            if (line % 2 == 0 && line < 8) {
                lines.add(new TextComponentString(""));
            }
        }
        GoggleOverlayRenderer.preview(this.mc, lines);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        this.moveTo(mouseX, mouseY);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long sinceClick) {
        this.moveTo(mouseX, mouseY);
    }

    private void moveTo(int mouseX, int mouseY) {
        ClientConfig.OVERLAY_OFFSET_X = mouseX - this.width / 2;
        ClientConfig.OVERLAY_OFFSET_Y = mouseY - this.height / 2;
    }

    @Override
    public void onGuiClosed() {
        ClientConfig.saveOverlayOffset();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}

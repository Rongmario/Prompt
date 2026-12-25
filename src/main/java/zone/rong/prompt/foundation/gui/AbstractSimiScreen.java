/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui;

import java.io.IOException;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import zone.rong.prompt.foundation.gui.widget.AbstractSimiWidget;

/**
 * A window in the middle of the screen with widgets on it. Mirrors Catnip's
 * {@code AbstractSimiScreen}.
 *
 * <p>Widgets go in {@link #buttonList} through {@code addButton}, like any other 1.12.2 button.
 */
@SideOnly(Side.CLIENT)
public abstract class AbstractSimiScreen extends GuiScreen {

    protected int windowWidth;

    protected int windowHeight;

    protected int windowXOffset;

    protected int windowYOffset;

    protected int guiLeft;

    protected int guiTop;

    /** Has to be called before {@code super.initGui()}. */
    protected void setWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
    }

    /** Has to be called before {@code super.initGui()}. */
    protected void setWindowOffset(int xOffset, int yOffset) {
        this.windowXOffset = xOffset;
        this.windowYOffset = yOffset;
    }

    @Override
    public void initGui() {
        this.guiLeft = (this.width - this.windowWidth) / 2 + this.windowXOffset;
        this.guiTop = (this.height - this.windowHeight) / 2 + this.windowYOffset;
    }

    @Override
    public void updateScreen() {
        AbstractSimiWidget.tickAll(this.buttonList);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /** 1.12.2 passes the frame's length, so the partial tick is looked up. */
    @Override
    public void drawScreen(int mouseX, int mouseY, float frameTime) {
        float partialTicks = this.mc.getRenderPartialTicks();
        this.renderWindowBackground(mouseX, mouseY, partialTicks);
        this.renderWindow(mouseX, mouseY, partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderWindowForeground(mouseX, mouseY, partialTicks);
        AbstractSimiWidget.renderTooltips(this.buttonList, mouseX, mouseY, this.width, this.height);
    }

    protected void renderWindowBackground(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
    }

    protected abstract void renderWindow(int mouseX, int mouseY, float partialTicks);

    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {}

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button instanceof AbstractSimiWidget widget) {
            widget.runCallback();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Integer.signum(Mouse.getEventDWheel());
        if (wheel != 0) {
            int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
            int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
            this.mouseScrolled(mouseX, mouseY, wheel);
        }
    }

    /** The wheel is 1 away from the player and -1 toward them. Returns whether anything moved. */
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        return AbstractSimiWidget.scrollAll(this.buttonList, mouseX, mouseY, wheel);
    }

    /** A screen with a text field handles what is typed into it before calling this. */
    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        super.keyTyped(typedChar, keyCode);
        if (this.mc.gameSettings.keyBindInventory.isActiveAndMatches(keyCode)) {
            this.mc.displayGuiScreen(null);
        }
    }
}

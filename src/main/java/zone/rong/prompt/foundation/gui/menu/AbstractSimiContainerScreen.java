/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.menu;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.widget.AbstractSimiWidget;

/** {@code AbstractSimiScreen} for a window with slots. */
@SideOnly(Side.CLIENT)
public abstract class AbstractSimiContainerScreen<T extends Container> extends GuiContainer {

    protected final T menu;

    protected int windowXOffset;

    protected int windowYOffset;

    protected AbstractSimiContainerScreen(T menu) {
        super(menu);
        this.menu = menu;
    }

    /** Has to be called before {@code super.initGui()}. */
    protected void setWindowSize(int width, int height) {
        this.xSize = width;
        this.ySize = height;
    }

    /** Has to be called before {@code super.initGui()}. */
    protected void setWindowOffset(int xOffset, int yOffset) {
        this.windowXOffset = xOffset;
        this.windowYOffset = yOffset;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.guiLeft += this.windowXOffset;
        this.guiTop += this.windowYOffset;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        AbstractSimiWidget.tickAll(this.buttonList);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float frameTime) {
        float partialTicks = this.mc.getRenderPartialTicks();
        this.drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderForeground(mouseX, mouseY, partialTicks);
    }

    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        this.renderHoveredToolTip(mouseX, mouseY);
        AbstractSimiWidget.renderTooltips(this.buttonList, mouseX, mouseY, this.width, this.height);
    }

    /** Where the screen draws outside its window. */
    public List<Rectangle> getExtraAreas() {
        return List.of();
    }

    public int getLeftOfCentered(int textureWidth) {
        return this.guiLeft - this.windowXOffset + (this.xSize - textureWidth) / 2;
    }

    public void renderPlayerInventory(int x, int y) {
        AllGuiTextures.PLAYER_INVENTORY.render(x, y);
        this.fontRenderer.drawString(I18n.format("container.inventory"), x + 8, y + 6, 0x404040);
    }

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
}

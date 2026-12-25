/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.widget;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.gui.ComponentRenderer;

/**
 * A button that can tick, scroll and explain itself. Mirrors Catnip's {@code AbstractSimiWidget}.
 *
 * <p>1.12.2 screens only pass draws and clicks on, so both screen bases call the static methods
 * here for the rest.
 */
@SideOnly(Side.CLIENT)
public abstract class AbstractSimiWidget extends GuiButton {

    public static final int HEADER_RGB = 0x5391E1;

    public static final int HINT_RGB = 0x96B7E0;

    /** Keeps the tooltip at this offset into the widget. The mouse carries it while this is -1. */
    public int lockedTooltipX = -1;

    public int lockedTooltipY = -1;

    protected final List<MutableComponent> toolTip = new ArrayList<>();

    private Runnable onClick = () -> {};

    protected AbstractSimiWidget(int x, int y, int width, int height) {
        super(0, x, y, width, height, "");
    }

    @SuppressWarnings("unchecked")
    public <T extends AbstractSimiWidget> T withCallback(Runnable callback) {
        this.onClick = callback;
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public <T extends AbstractSimiWidget> T setActive(boolean active) {
        this.enabled = active;
        return (T) this;
    }

    public List<MutableComponent> getToolTip() {
        return this.toolTip;
    }

    public void runCallback() {
        this.onClick.run();
    }

    public void tick() {}

    /** Returns whether the widget used the wheel. */
    public boolean mouseScrolled(int wheel) {
        return false;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (this.visible) {
            this.hovered = this.mousePressed(mc, mouseX, mouseY);
            this.doRender(mouseX, mouseY, partialTicks);
        }
    }

    protected abstract void doRender(int mouseX, int mouseY, float partialTicks);

    public static void tickAll(List<GuiButton> buttons) {
        for (GuiButton button : buttons) {
            if (button instanceof AbstractSimiWidget widget) {
                widget.tick();
            }
        }
    }

    /** Only the first widget under the mouse gets the wheel. */
    public static boolean scrollAll(List<GuiButton> buttons, int mouseX, int mouseY, int wheel) {
        for (GuiButton button : buttons) {
            if (button instanceof AbstractSimiWidget widget
                && widget.mousePressed(Minecraft.getMinecraft(), mouseX, mouseY)) {
                return widget.mouseScrolled(wheel);
            }
        }
        return false;
    }

    /** Runs after every widget is drawn, because 1.12.2 draws a tooltip without any depth. */
    public static void renderTooltips(List<GuiButton> buttons, int mouseX, int mouseY, int screenWidth,
                                      int screenHeight) {
        for (GuiButton button : buttons) {
            if (button instanceof AbstractSimiWidget widget && widget.visible && widget.hovered
                && !widget.toolTip.isEmpty()) {
                int x = widget.lockedTooltipX == -1 ? mouseX : widget.lockedTooltipX + widget.x;
                int y = widget.lockedTooltipY == -1 ? mouseY : widget.lockedTooltipY + widget.y;
                ComponentRenderer.drawTooltip(widget.toolTip, x, y, screenWidth, screenHeight);
            }
        }
    }
}

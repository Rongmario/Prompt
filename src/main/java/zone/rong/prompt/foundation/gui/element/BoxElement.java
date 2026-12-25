/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.element;

import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.foundation.gui.ScreenElement;

/**
 * A framed box around an area, vanilla's tooltip box unless told otherwise. The frame reaches
 * {@code borderOffset + 2} pixels past the area on every side.
 */
@SideOnly(Side.CLIENT)
public final class BoxElement implements ScreenElement {

    public static final int VANILLA_BACKGROUND = 0xF0100010;
    public static final int VANILLA_BORDER_TOP = 0x505000FF;
    public static final int VANILLA_BORDER_BOTTOM = 0x5028007F;

    private int x;
    private int y;
    private int z = 300;
    private int width = 16;
    private int height = 16;
    private int borderOffset = 2;
    private int background = VANILLA_BACKGROUND;
    private int borderTop = VANILLA_BORDER_TOP;
    private int borderBottom = VANILLA_BORDER_BOTTOM;

    public BoxElement at(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public BoxElement withBounds(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public BoxElement withBorderOffset(int borderOffset) {
        this.borderOffset = borderOffset;
        return this;
    }

    public BoxElement withBackground(int argb) {
        this.background = argb;
        return this;
    }

    public BoxElement gradientBorder(int top, int bottom) {
        this.borderTop = top;
        this.borderBottom = bottom;
        return this;
    }

    public static int scaleAlpha(int argb, float factor) {
        return (int) ((argb >>> 24) * factor) << 24 | argb & 0xFFFFFF;
    }

    @Override
    public void render(int x, int y) {
        this.at(x, y).render();
    }

    public void render() {
        int left = this.x - this.borderOffset - 1;
        int top = this.y - this.borderOffset - 1;
        int right = this.x + this.width + this.borderOffset + 1;
        int bottom = this.y + this.height + this.borderOffset + 1;

        this.fill(left, top - 1, right, bottom + 1, this.background, this.background);
        this.fill(left - 1, top, left, bottom, this.background, this.background);
        this.fill(right, top, right + 1, bottom, this.background, this.background);
        this.fill(left, top + 1, left + 1, bottom - 1, this.borderTop, this.borderBottom);
        this.fill(right - 1, top + 1, right, bottom - 1, this.borderTop, this.borderBottom);
        this.fill(left, top, right, top + 1, this.borderTop, this.borderTop);
        this.fill(left, bottom - 1, right, bottom, this.borderBottom, this.borderBottom);
    }

    private void fill(int left, int top, int right, int bottom, int from, int to) {
        GuiUtils.drawGradientRect(this.z, left, top, right, bottom, from, to);
    }
}

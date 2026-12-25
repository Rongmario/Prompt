/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.widget;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.ScreenElement;

@SideOnly(Side.CLIENT)
public class IconButton extends AbstractSimiWidget {

    protected ScreenElement icon;

    /** Marks the button as the chosen one. */
    public boolean green;

    public IconButton(int x, int y, ScreenElement icon) {
        this(x, y, 18, 18, icon);
    }

    public IconButton(int x, int y, int width, int height, ScreenElement icon) {
        super(x, y, width, height);
        this.icon = icon;
    }

    @Override
    protected void doRender(int mouseX, int mouseY, float partialTicks) {
        // An inactive button still explains itself.
        this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width
            && mouseY < this.y + this.height;

        AllGuiTextures button = !this.enabled ? AllGuiTextures.BUTTON_DISABLED
            : this.hovered && Mouse.isButtonDown(0) ? AllGuiTextures.BUTTON_DOWN
            : this.hovered ? AllGuiTextures.BUTTON_HOVER
            : this.green ? AllGuiTextures.BUTTON_GREEN : AllGuiTextures.BUTTON;
        button.render(this.x, this.y);
        this.icon.render(this.x + 1, this.y + 1);
    }

    public void setToolTip(MutableComponent text) {
        this.toolTip.clear();
        this.toolTip.add(text);
    }

    public void setIcon(ScreenElement icon) {
        this.icon = icon;
    }
}

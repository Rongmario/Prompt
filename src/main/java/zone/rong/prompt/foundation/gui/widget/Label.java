/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;

/** One line of text in one colour. The text's own style is left out, as upstream does. */
@SideOnly(Side.CLIENT)
public class Label extends AbstractSimiWidget {

    public MutableComponent text;

    public String suffix = "";

    protected boolean hasShadow;

    protected int color = 0xFFFFFF;

    public Label(int x, int y, MutableComponent text) {
        super(x, y, Minecraft.getMinecraft().fontRenderer.getStringWidth(text.getString()), 10);
        this.text = text;
    }

    public Label colored(int color) {
        this.color = color;
        return this;
    }

    public Label withShadow() {
        this.hasShadow = true;
        return this;
    }

    public Label withSuffix(String suffix) {
        this.suffix = suffix;
        return this;
    }

    /** Cuts the front or the back off a text that is too wide, and puts dots there. */
    public void setTextAndTrim(MutableComponent newText, boolean trimFront, int maxWidth) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        String full = newText.getString();
        if (font.getStringWidth(full) <= maxWidth) {
            this.text = newText;
            return;
        }
        String dots = "...";
        String kept = font.trimStringToWidth(full, maxWidth - font.getStringWidth(dots), trimFront);
        this.text = Component.literal(trimFront ? dots + kept : kept + dots).withStyle(newText.style());
    }

    @Override
    protected void doRender(int mouseX, int mouseY, float partialTicks) {
        if (this.text == null || this.text.getString().isEmpty()) {
            return;
        }
        String shown = this.text.getUnformattedComponentText() + this.suffix;
        Minecraft.getMinecraft().fontRenderer.drawString(shown, this.x, this.y, this.color,
            this.hasShadow);
    }
}

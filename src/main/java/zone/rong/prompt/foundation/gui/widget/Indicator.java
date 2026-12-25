/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.widget;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** The little lamp over a button. */
@SideOnly(Side.CLIENT)
public class Indicator extends AbstractSimiWidget {

    public State state = State.OFF;

    public Indicator(int x, int y) {
        super(x, y, AllGuiTextures.INDICATOR.getWidth(), AllGuiTextures.INDICATOR.getHeight());
    }

    @Override
    protected void doRender(int mouseX, int mouseY, float partialTicks) {
        AllGuiTextures lamp = switch (this.state) {
            case OFF -> AllGuiTextures.INDICATOR;
            case ON -> AllGuiTextures.INDICATOR_WHITE;
            case RED -> AllGuiTextures.INDICATOR_RED;
            case YELLOW -> AllGuiTextures.INDICATOR_YELLOW;
            case GREEN -> AllGuiTextures.INDICATOR_GREEN;
        };
        lamp.render(this.x, this.y);
    }

    public enum State {
        OFF, ON, RED, YELLOW, GREEN
    }
}

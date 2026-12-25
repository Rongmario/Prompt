/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.widget;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;

/** Scrolls through named options, and lists the ones around the chosen one in its tooltip. */
@SideOnly(Side.CLIENT)
public class SelectionScrollInput extends ScrollInput {

    /** At most this many options are listed at a time. */
    private static final int LISTED = 16;

    protected List<? extends MutableComponent> options = List.of();

    public SelectionScrollInput(int x, int y, int width, int height) {
        super(x, y, width, height);
        this.inverted();
    }

    public ScrollInput forOptions(List<? extends MutableComponent> options) {
        this.options = options;
        this.max = options.size();
        this.format(options::get);
        this.updateTooltip();
        return this;
    }

    @Override
    protected void addValueLines() {
        int first = Math.max(Math.min(this.max - LISTED, this.state - 7), this.min);
        int last = Math.min(Math.max(this.min + LISTED, this.state + 8), this.max);

        // An ellipsis that hides one option takes as much room as the option.
        if (this.min + 1 == first) {
            first--;
        }
        if (this.max - 1 == last) {
            last++;
        }

        if (first > this.min) {
            this.toolTip.add(Component.literal("> ...").withStyle(TextFormatting.GRAY));
        }
        for (int i = first; i < last; i++) {
            boolean chosen = i == this.state;
            this.toolTip.add(Component.literal(chosen ? "-> " : "> ").append(this.options.get(i).copy())
                .withStyle(chosen ? TextFormatting.WHITE : TextFormatting.GRAY));
        }
        if (last < this.max) {
            this.toolTip.add(Component.literal("> ...").withStyle(TextFormatting.GRAY));
        }
    }

    @Override
    protected void addInstructions() {
        this.addInstruction("gui.scrollInput.scrollToSelect");
    }
}

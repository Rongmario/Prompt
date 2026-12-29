/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import net.minecraft.tileentity.TileEntitySign;

public abstract class PercentOrProgressBarDisplaySource extends SingleLineDisplaySource {

    protected PercentOrProgressBarDisplaySource(String name) {
        super(name);
    }

    /** From 0 to 1, or null when there is nothing to measure. */
    protected abstract Float getProgress(DisplayLinkContext context);

    protected abstract boolean progressBarActive(DisplayLinkContext context);

    protected String formatNumeric(DisplayLinkContext context, float progress) {
        return Math.max(0, Math.min(100, (int) (progress * 100))) + "%";
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return this.progressBarActive(context) ? "pixel" : "numeric";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        Float progress = this.getProgress(context);
        if (progress == null) {
            return "";
        }
        if (!this.progressBarActive(context)) {
            return this.formatNumeric(context, progress);
        }
        String label = context.config().getString("Label");
        int length = Math.min(128,
            stats.maxColumns() - (label.isEmpty() ? 0 : label.length() + 1));
        // The bar's blocks are wider than a sign's average letter.
        if (context.getTargetBlockEntity() instanceof TileEntitySign) {
            length = length * 6 / 9;
        } else if (context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity) {
            length = length * 7 / 9;
        }
        length = Math.max(0, length);
        int filled = (int) (Math.max(0, Math.min(1, progress)) * length);
        return "\u2588".repeat(filled) + "\u2592".repeat(length - filled);
    }
}

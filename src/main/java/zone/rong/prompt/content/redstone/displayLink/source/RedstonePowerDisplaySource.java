/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.PercentOrProgressBarDisplaySource;

public class RedstonePowerDisplaySource extends PercentOrProgressBarDisplaySource {

    public RedstonePowerDisplaySource() {
        super("redstone_power");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return true;
    }

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Mode", "display_source.redstone_power.display",
            "display_source.redstone_power.number",
            "display_source.redstone_power.progress_bar"));
    }

    @Override
    protected Float getProgress(DisplayLinkContext context) {
        return context.world().getRedstonePowerFromNeighbors(context.sourcePos()) / 15.0F;
    }

    @Override
    protected String formatNumeric(DisplayLinkContext context, float progress) {
        return String.valueOf(Math.round(progress * 15));
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return context.config().getInteger("Mode") != 0;
    }
}

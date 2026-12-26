/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.PercentOrProgressBarDisplaySource;

public class FillLevelDisplaySource extends PercentOrProgressBarDisplaySource {

    public FillLevelDisplaySource() {
        super("fill_level");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof ThresholdSwitchBlockEntity;
    }

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Mode", "display_source.fill_level.display",
            "display_source.fill_level.percent", "display_source.fill_level.progress_bar"));
    }

    @Override
    protected Float getProgress(DisplayLinkContext context) {
        if (!(context.getSourceBlockEntity() instanceof ThresholdSwitchBlockEntity switchEntity)) {
            return null;
        }
        int range = switchEntity.getMaxLevel() - switchEntity.getMinLevel();
        return range <= 0 ? 0
            : Math.max(0, switchEntity.getStockLevel() - switchEntity.getMinLevel())
                / (float) range;
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return context.config().getInteger("Mode") != 0;
    }
}

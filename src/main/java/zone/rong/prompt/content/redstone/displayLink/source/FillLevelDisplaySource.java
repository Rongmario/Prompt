/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Collections;
import java.util.List;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * How full the inventory a threshold switch watches is, as a percentage.
 */
public class FillLevelDisplaySource extends DisplaySource {

    public FillLevelDisplaySource() {
        super("fill_level");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof ThresholdSwitchBlockEntity;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        TileEntity source = context.getSourceBlockEntity();
        if (!(source instanceof ThresholdSwitchBlockEntity switchEntity)) {
            return Collections.singletonList("0%");
        }
        int max = switchEntity.getMaxLevel();
        int level = switchEntity.getStockLevel();
        if (max <= 0 || level < 0) {
            return Collections.singletonList("0%");
        }
        return Collections.singletonList(level * 100 / max + "%");
    }
}

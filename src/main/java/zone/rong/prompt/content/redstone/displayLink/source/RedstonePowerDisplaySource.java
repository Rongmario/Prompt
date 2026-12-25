/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Collections;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * The redstone strength reaching the block the link is attached to.
 */
public class RedstonePowerDisplaySource extends DisplaySource {

    public RedstonePowerDisplaySource() {
        super("redstone_power");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return true;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        return Collections.singletonList(
            String.valueOf(context.world().getRedstonePowerFromNeighbors(context.sourcePos())));
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

public class BoilerDisplaySource extends DisplaySource {

    public BoilerDisplaySource() {
        super("boiler_status");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof FluidTankBlockEntity;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        if (stats.maxRows() < 2) {
            return List.of(text("boiler.no_space") + " " + text("boiler.no_space_2"));
        }
        if (stats.maxRows() < 4) {
            return List.of(text("boiler.no_space"), text("boiler.no_space_2"));
        }
        List<String> lines = context.getSourceBlockEntity() instanceof FluidTankBlockEntity tank
            ? tank.boilerDisplayLines() : List.of();
        return stats.book() && !lines.isEmpty() ? List.of(String.join("\n", lines)) : lines;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Collections;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/** The floor an elevator was last at, read off any of its contacts. */
public class CurrentFloorDisplaySource extends DisplaySource {

    public CurrentFloorDisplaySource() {
        super("current_floor");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof ElevatorContactBlockEntity;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        TileEntity source = context.getSourceBlockEntity();
        return Collections.singletonList(
            source instanceof ElevatorContactBlockEntity contact ? contact.getCurrentFloor() : "");
    }
}

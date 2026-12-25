/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * A display board, written a line at a time. It only takes text while it is turning.
 */
public class DisplayBoardTarget extends DisplayTarget {

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity;
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity board)) {
            return;
        }
        FlapDisplayBlockEntity controller = board.getController();
        if (!controller.isRunning()) {
            return;
        }
        for (int index = 0; index < text.size(); index++) {
            controller.setLine(line + index, text.get(index));
        }
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity board)) {
            return new DisplayTargetStats(1, 16);
        }
        FlapDisplayBlockEntity controller = board.getController();
        return new DisplayTargetStats(controller.getLineCount(), controller.getMaxCharCount());
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * A row of nixie tubes, two characters to a pair.
 */
public class NixieTubeDisplayTarget extends DisplayTarget {

    @Override
    public boolean isValidFor(TileEntity blockEntity) {
        return blockEntity instanceof NixieTubeBlockEntity;
    }

    @Override
    public String lineKey() {
        return "display_target.single_line";
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (text.isEmpty()) {
            return;
        }
        String content = text.get(0);
        NixieTubeBlock.walkNixies(context.world(), context.targetPos(),
            (currentPos, rowPosition) -> {
                TileEntity blockEntity = context.world().getTileEntity(currentPos);
                if (blockEntity instanceof NixieTubeBlockEntity nixie) {
                    nixie.displayCustomText(content, rowPosition);
                }
            });
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        int[] pairs = {0};
        NixieTubeBlock.walkNixies(context.world(), context.targetPos(),
            (currentPos, rowPosition) -> pairs[0]++);
        return new DisplayTargetStats(1, pairs[0] * 2);
    }
}

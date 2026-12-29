/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class NixieTubeDisplaySource extends SingleLineDisplaySource {

    public NixieTubeDisplaySource() {
        super("nixie_tube");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof NixieTubeBlockEntity;
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return !(context.getTargetBlockEntity() instanceof NixieTubeBlockEntity);
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof NixieTubeBlockEntity nixie
            && nixie.getFullText().matches("-?\\d+") ? "numeric" : "alphabet";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        return context.getSourceBlockEntity() instanceof NixieTubeBlockEntity nixie
            ? nixie.getFullText() : "";
    }
}

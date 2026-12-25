/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Collections;
import java.util.List;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * The strength a nixie pair is showing, or the whole of its row's text.
 */
public class NixieTubeDisplaySource extends DisplaySource {

    public NixieTubeDisplaySource() {
        super("nixie_tube");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof NixieTubeBlockEntity;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        TileEntity source = context.getSourceBlockEntity();
        return Collections.singletonList(source instanceof NixieTubeBlockEntity nixie
            ? nixie.getFullText() : "0");
    }
}

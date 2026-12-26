/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.ArrayList;
import java.util.List;

import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/** A line for each gauge panel wired to the link, with its stock and whether that is enough. */
public class GaugeStatusDisplaySource extends DisplaySource {

    public GaugeStatusDisplaySource() {
        super("gauge_status");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return !context.panels().isEmpty();
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<String> lines = new ArrayList<>();
        for (FactoryPanelPosition position : context.panels()) {
            FactoryPanelBehaviour panel = FactoryPanelBehaviour.at(context.world(), position);
            if (panel == null || lines.size() >= stats.maxRows()) {
                continue;
            }
            String mark = panel.getAmount() == 0 ? " " : panel.satisfied ? "\u2714"
                : panel.getPromised() != 0 ? "\u2191" : "\u25aa";
            lines.add(panel.getLevelInStorage() + " " + mark + " "
                + panel.getFilter().getDisplayName());
        }
        return lines;
    }
}

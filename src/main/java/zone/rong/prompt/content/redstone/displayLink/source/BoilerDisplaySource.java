/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import java.util.ArrayList;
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

    /** A label and then its bar, under the heading. */
    @Override
    public List<List<String>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<String> lines = this.provideText(context, stats);
        if (lines.size() < 4) {
            return super.provideFlapDisplayText(context, stats);
        }
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of(lines.getFirst()));
        for (String line : lines.subList(1, lines.size())) {
            int split = line.lastIndexOf(' ');
            rows.add(List.of(line.substring(0, split), line.substring(split + 1).replace('|', '\u2588')));
        }
        return rows;
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity display,
                                      FlapDisplayLayout layout, List<List<String>> rows, int row) {
        if (row == 0 || rows.get(row).size() < 2) {
            super.loadFlapDisplayLayout(context, display, layout, rows, row);
            return;
        }
        if (layout.isLayout("Boiler")) {
            return;
        }
        int labelLength = rows.stream().skip(1).mapToInt(values -> values.getFirst().length()).max().orElse(0);
        int characters = display.getMaxCharCount(1);
        labelLength = Math.min(characters, labelLength);
        layout.configure("Boiler", List.of(
            new FlapDisplaySection(labelLength * FlapDisplaySection.MONOSPACE, "alphabet", false, true),
            new FlapDisplaySection((characters - labelLength) * FlapDisplaySection.MONOSPACE,
                "pixel", false, false).wideFlaps()));
    }
}

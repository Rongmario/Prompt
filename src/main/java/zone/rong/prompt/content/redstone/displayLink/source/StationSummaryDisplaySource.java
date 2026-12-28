/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.utility.Glob;

/** Which trains are due at the stations a filter names, soonest first. */
public class StationSummaryDisplaySource extends DisplaySource {

    public StationSummaryDisplaySource() {
        super("station_summary");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof StationBlockEntity;
    }

    @Override
    public List<DisplayOption> options(DisplayLinkContext context) {
        return List.of(new DisplayOption("Filter", "display_source.station_summary.filter"));
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        String filter = context.config().getString("Filter");
        if (filter.isEmpty()
            && context.getSourceBlockEntity() instanceof StationBlockEntity block) {
            GlobalStation station = block.getStation();
            filter = station == null ? "" : station.name;
        }
        String regex = Glob.toRegexPattern(filter, "");
        List<ScheduleRuntime.Departure> due = new ArrayList<>();
        for (Train train : GlobalRailwayManager.get().trains().values()) {
            for (ScheduleRuntime.Departure departure : train.runtime.departures()) {
                if (departure.destination().matches(regex)) {
                    due.add(departure);
                }
            }
        }
        due.sort(Comparator.<ScheduleRuntime.Departure>comparingInt(departure ->
            departure.ticks() < 0 ? Integer.MAX_VALUE : Math.max(departure.ticks(), 199))
            .thenComparing(ScheduleRuntime.Departure::train));

        List<String> lines = new ArrayList<>();
        for (ScheduleRuntime.Departure departure : due) {
            if (lines.size() >= stats.maxRows()) {
                break;
            }
            String line = time(departure.ticks()) + " " + departure.train() + " "
                + departure.title();
            // With a wildcard, what differs between the matches is the platform.
            if (filter.contains("*")) {
                String platform = departure.destination();
                for (String part : filter.split("\\*")) {
                    if (!part.isEmpty()) {
                        platform = platform.replace(part, "");
                    }
                }
                line += " " + platform.replace("*", "?").trim();
            }
            lines.add(line);
        }
        if (!lines.isEmpty()) {
            context.link().award(AllAdvancements.DISPLAY_BOARD);
        }
        return lines;
    }

    private static String time(int ticks) {
        if (ticks < 0 || ticks >= 12000 - 15 * 20) {
            return "~";
        }
        if (ticks < 200) {
            return text("departure.now");
        }
        int minutes = ticks / 1200;
        int seconds = (ticks / 20 % 60 + 14) / 15 * 15;
        if (seconds == 60) {
            minutes++;
            seconds = 0;
        }
        return minutes > 0 ? text("departure.minutes", minutes)
            : text("departure.seconds", seconds);
    }
}

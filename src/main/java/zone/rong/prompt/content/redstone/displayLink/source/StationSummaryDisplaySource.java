/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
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
        return this.provideFlapDisplayText(context, stats).stream()
            .map(row -> {
                String minutes = row.getFirst();
                String time = minutes.isEmpty() ? row.get(1) : text("departure.minutes", minutes);
                return time + " " + String.join(" ", row.subList(2, row.size()));
            })
            .toList();
    }

    /** Minutes and the rest of the time, the train, its title, and the platform where they differ. */
    @Override
    public List<List<String>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        String filter = filter(context);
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

        List<List<String>> rows = new ArrayList<>();
        for (ScheduleRuntime.Departure departure : due) {
            if (rows.size() >= stats.maxRows()) {
                break;
            }
            List<String> row = new ArrayList<>(time(departure.ticks()));
            row.add(departure.train());
            row.add(departure.title());
            // With a wildcard, what differs between the matches is the platform.
            if (filter.contains("*")) {
                String platform = departure.destination();
                for (String part : filter.split("\\*")) {
                    if (!part.isEmpty()) {
                        platform = platform.replace(part, "");
                    }
                }
                row.add(platform.replace("*", "?").trim());
            }
            rows.add(row);
        }
        if (!rows.isEmpty()) {
            context.link().award(AllAdvancements.DISPLAY_BOARD);
        }
        return rows;
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity display,
                                      FlapDisplayLayout layout, List<List<String>> rows, int row) {
        boolean platforms = filter(context).contains("*");
        String key = "StationSummary_" + platforms;
        if (layout.isLayout(key)) {
            return;
        }
        float space = FlapDisplaySection.MONOSPACE;
        float gap = 8;
        float timeWidth = 20;
        float total = display.xSize * 32.0F - 4 - gap * 2 - timeWidth - space;
        float platformWidth = 0;
        if (platforms) {
            platformWidth = (int) (Math.min(3 * space, total - gap) / space) * space;
            total -= platformWidth > 0 ? platformWidth + gap : 0;
        }
        int name = (int) (total / 2 / space);
        int title = Math.round(total / 2 / space);
        List<FlapDisplaySection> sections = new ArrayList<>(List.of(
            new FlapDisplaySection(space, "numeric", false, false),
            new FlapDisplaySection(timeWidth, "arrival_time", true, true),
            new FlapDisplaySection(name * space, "alphabet", false, name > 0),
            new FlapDisplaySection(title * space, "alphabet", false, platforms && title > 0 && platformWidth > 0)));
        if (platforms) {
            sections.add(new FlapDisplaySection(platformWidth, "numeric", false, false).rightAligned());
        }
        layout.configure(key, sections);
    }

    private static String filter(DisplayLinkContext context) {
        String filter = context.config().getString("Filter");
        if (filter.isEmpty()
            && context.getSourceBlockEntity() instanceof StationBlockEntity block) {
            GlobalStation station = block.getStation();
            filter = station == null ? "" : station.name;
        }
        return filter;
    }

    private static List<String> time(int ticks) {
        if (ticks < 0 || ticks >= 12000 - 15 * 20) {
            return List.of("", "~");
        }
        if (ticks < 200) {
            return List.of("", text("departure.now"));
        }
        int minutes = ticks / 1200;
        int seconds = (ticks / 20 % 60 + 14) / 15 * 15;
        if (seconds == 60) {
            minutes++;
            seconds = 0;
        }
        return minutes > 0 ? List.of(Integer.toString(minutes), text("departure.min"))
            : List.of("", text("departure.seconds", seconds));
    }
}

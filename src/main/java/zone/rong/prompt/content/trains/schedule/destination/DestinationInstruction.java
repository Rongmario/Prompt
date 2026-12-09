/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.schedule.destination;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.station.GlobalStation;

/**
 * Go to a station whose name matches a filter. A {@code *} in the filter stands for any run of
 * characters, so one entry can name a group of stations and the train takes the cheapest.
 */
public class DestinationInstruction extends ScheduleInstruction {

    private static final String FILTER_KEY = "Filter";

    public DestinationInstruction() {}

    public DestinationInstruction(String filter) {
        this.data.setString(FILTER_KEY, filter);
    }

    public String getFilter() {
        return this.data.getString(FILTER_KEY);
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.NAMESPACE, "destination");
    }

    @Override
    public boolean supportsConditions() {
        return true;
    }

    @Override
    public @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world) {
        Train train = runtime.train;
        if (train.graph == null) {
            return null;
        }

        String regex = toRegex(this.getFilter());
        List<GlobalStation> candidates = new ArrayList<>();
        for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
            if (station.name.matches(regex)) {
                candidates.add(station);
            }
        }

        DiscoveredPath best = train.navigation.findPathTo(candidates, Double.MAX_VALUE);
        if (best == null) {
            if (candidates.isEmpty()) {
                train.status.failedNavigationNoTarget(this.getFilter());
            } else {
                train.status.failedNavigation();
            }
            runtime.startCooldown();
            return null;
        }
        return best;
    }

    /** The filter is a glob, so everything but {@code *} is matched literally. */
    private static String toRegex(String filter) {
        StringBuilder builder = new StringBuilder();
        for (String part : filter.split("\\*", -1)) {
            if (builder.length() > 0) {
                builder.append(".*");
            }
            builder.append(Pattern.quote(part));
        }
        return builder.toString();
    }
}

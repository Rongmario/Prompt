/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.destination;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.foundation.utility.Glob;

/**
 * Go to a station whose name matches a filter. The filter is a {@link Glob}, so one entry can name
 * a group of stations and the train takes the cheapest.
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
        return new ResourceLocation(Prompt.ID, "destination");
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

        String regex = Glob.toRegexPattern(this.getFilter(), "");
        List<GlobalStation> candidates = new ArrayList<>();
        for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
            // A stop added by clicking holds the name as it stands, wildcards and all.
            if (station.name.equals(this.getFilter()) || station.name.matches(regex)) {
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
}

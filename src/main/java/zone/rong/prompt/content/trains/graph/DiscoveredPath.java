/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import java.util.List;

import zone.rong.prompt.content.trains.station.GlobalStation;

/**
 * A route the pathfinder found: the edges to take, where it ends, and what it costs.
 *
 * <p>A negative distance means the destination is behind the train, so it has to reverse to get
 * there. The cost is the distance plus the penalties for signals and other trains in the way.
 */
public class DiscoveredPath {

    public final List<TrackNode[]> path;
    public final GlobalStation destination;
    public final double distance;
    public final double cost;

    public DiscoveredPath(double distance, double cost, List<TrackNode[]> path,
                          GlobalStation destination) {
        this.distance = distance;
        this.cost = cost;
        this.path = path;
        this.destination = destination;
    }
}

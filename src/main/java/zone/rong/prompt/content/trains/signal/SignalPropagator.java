/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.EdgeData;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;

/**
 * Spreads signal blocks along the track.
 *
 * <p>Placing a signal walks outwards from it in one direction, handing every edge it crosses the
 * new group's id and stopping at the next signal, which is then told to update its own side. That
 * walk is what makes the stretch between two signals a block of its own.
 */
public final class SignalPropagator {

    private SignalPropagator() {}

    /** The groups either side of a removed signal are dropped, and its neighbours re-spread. */
    public static void onSignalRemoved(TrackGraph graph, SignalBoundary signal) {
        for (boolean front : new boolean[] { true, false }) {
            UUID id = signal.getGroup(front);
            if (id != null) {
                GlobalRailwayManager.get().getSignalEdgeGroups().remove(id);
            }

            walkSignals(graph, signal, front, boundary -> {
                boundary.signal.queueUpdate(boundary.node);
                return false;
            }, data -> {
                if (!data.hasSignalBoundaries()) {
                    data.setSingleSignalGroup(EdgeData.PASSIVE_GROUP);
                    return true;
                }
                return false;
            }, false);
        }
    }

    /** New track joins no signal block, so the signals around it re-spread over it. */
    public static void notifySignalsOfNewNode(TrackGraph graph, TrackNode node) {
        List<TrackNode[]> frontier = new ArrayList<>();
        frontier.add(new TrackNode[] { node, null });
        walkSignals(graph, frontier, boundary -> {
            boundary.signal.queueUpdate(boundary.node);
            return false;
        }, data -> {
            if (!data.hasSignalBoundaries()) {
                data.setSingleSignalGroup(EdgeData.PASSIVE_GROUP);
                return true;
            }
            return false;
        }, false);
    }

    /** The signals next reachable from one side, each with the side of it a train would meet. */
    public static Map<UUID, Boolean> collectChainedSignals(TrackGraph graph, SignalBoundary signal,
                                                           boolean front) {
        Map<UUID, Boolean> chain = new HashMap<>();
        walkSignals(graph, signal, front, boundary -> {
            chain.put(boundary.signal.getId(), !boundary.signal.isPrimary(boundary.node));
            return false;
        }, data -> false, true);
        return chain;
    }

    public static void propagateSignalGroup(TrackGraph graph, SignalBoundary signal, boolean front) {
        Map<UUID, SignalEdgeGroup> globalGroups = GlobalRailwayManager.get().getSignalEdgeGroups();

        SignalEdgeGroup group = new SignalEdgeGroup(UUID.randomUUID());
        globalGroups.put(group.id, group);
        signal.setGroup(front, group.id);

        walkSignals(graph, signal, front, boundary -> {
            UUID current = boundary.signal.getGroup(boundary.node);
            // Both directions of an edge are handed the group, so the second pass must not drop
            // the group the first pass just wrote.
            if (current != null && !current.equals(group.id)) {
                globalGroups.remove(current);
            }
            boundary.signal.setGroupAndUpdate(boundary.node, group.id);
            return true;
        }, data -> {
            UUID single = data.getSingleSignalGroup();
            if (single != null && !single.equals(group.id)) {
                globalGroups.remove(single);
            }
            data.setSingleSignalGroup(group.id);
            return true;
        }, false);
    }

    /**
     * Walks away from one side of {@code signal}. The edge the signal itself sits on is handled
     * first, because a second signal on that same edge ends the walk before it starts.
     */
    private static void walkSignals(TrackGraph graph, SignalBoundary signal, boolean front,
                                    Predicate<ReachedBoundary> boundaryCallback,
                                    Predicate<EdgeData> nonBoundaryCallback,
                                    boolean forCollection) {
        TrackNode node1 = graph.locateNode(signal.edgeLocation[front ? 0 : 1]);
        TrackNode node2 = graph.locateNode(signal.edgeLocation[front ? 1 : 0]);
        if (node1 == null || node2 == null) {
            return;
        }
        TrackEdge startEdge = graph.getConnection(node1, node2);
        TrackEdge oppositeEdge = graph.getConnection(node2, node1);
        if (startEdge == null) {
            return;
        }

        if (!forCollection) {
            notifyTrains(graph, startEdge, oppositeEdge);
        }

        SignalBoundary immediate = startEdge.getEdgeData()
            .next(EdgePointType.SIGNAL, signal.getLocationOn(startEdge));
        if (immediate != null) {
            boundaryCallback.test(new ReachedBoundary(node1, immediate));
            return;
        }

        List<TrackNode[]> frontier = new ArrayList<>();
        frontier.add(new TrackNode[] { node2, node1 });
        walkSignals(graph, frontier, boundaryCallback, nonBoundaryCallback, forCollection);
    }

    /** Collecting only follows turns a train could take. */
    private static void walkSignals(TrackGraph graph, List<TrackNode[]> frontier,
                                    Predicate<ReachedBoundary> boundaryCallback,
                                    Predicate<EdgeData> nonBoundaryCallback,
                                    boolean forCollection) {
        Set<TrackEdge> visited = new HashSet<>();

        while (!frontier.isEmpty()) {
            TrackNode[] pair = frontier.remove(0);
            TrackNode current = pair[0];
            TrackNode previous = pair[1];

            edgeWalk:
            for (Map.Entry<TrackNode, TrackEdge> entry
                : graph.getConnectionsFrom(current).entrySet()) {
                TrackNode next = entry.getKey();
                TrackEdge edge = entry.getValue();
                if (next == previous || !visited.add(edge)) {
                    continue;
                }
                if (forCollection && previous != null
                    && !graph.getConnection(previous, current).canTravelTo(edge)) {
                    continue;
                }

                TrackEdge opposite = graph.getConnection(next, current);
                if (opposite != null) {
                    visited.add(opposite);
                }

                for (TrackEdge side : new TrackEdge[] { edge, opposite }) {
                    if (side == null) {
                        continue;
                    }
                    EdgeData data = side.getEdgeData();

                    if (!data.hasSignalBoundaries()) {
                        if (nonBoundaryCallback.test(data)) {
                            notifyTrains(graph, side);
                        }
                        continue;
                    }

                    SignalBoundary boundary = data.next(EdgePointType.SIGNAL, 0);
                    if (boundary == null) {
                        continue;
                    }
                    if (boundaryCallback.test(new ReachedBoundary(current, boundary))) {
                        notifyTrains(graph, edge, opposite);
                    }
                    continue edgeWalk;
                }

                frontier.add(new TrackNode[] { next, current });
            }
        }
    }

    /** A train standing on a re-grouped edge has to work out what it occupies all over again. */
    public static void notifyTrains(TrackGraph graph, @Nullable TrackEdge... edges) {
        for (TrackEdge edge : edges) {
            if (edge == null) {
                continue;
            }
            for (Train train : GlobalRailwayManager.get().getTrains()) {
                if (train.graph != graph || train.updateSignalBlocks) {
                    continue;
                }
                train.forEachTravellingPoint(point -> {
                    if (point.edge == edge) {
                        train.updateSignalBlocks = true;
                    }
                });
            }
        }
    }

    /** The node the walk arrived from, and the boundary it arrived at. */
    private record ReachedBoundary(TrackNode node, SignalBoundary signal) {}
}

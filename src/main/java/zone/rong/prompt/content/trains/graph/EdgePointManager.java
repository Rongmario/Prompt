/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/**
 * Keeps the two edges of a node pair in step when a point is put on them or taken off. A point is
 * placed on one edge, but both directions of travel have to see it.
 */
public final class EdgePointManager {

    private EdgePointManager() {}

    public static void onEdgePointAdded(TrackGraph graph, TrackEdgePoint point) {
        forEachEdge(graph, point, (edge, node1, node2) -> edge.getEdgeData().addPoint(point));
    }

    public static void onEdgePointRemoved(TrackGraph graph, TrackEdgePoint point) {
        point.onRemoved(graph);
        forEachEdge(graph, point, (edge, node1, node2) -> edge.getEdgeData().removePoint(point));
    }

    private static void forEachEdge(TrackGraph graph, TrackEdgePoint point, EdgeAction action) {
        TrackNode node1 = graph.locateNode(point.edgeLocation[0]);
        TrackNode node2 = graph.locateNode(point.edgeLocation[1]);
        if (node1 == null || node2 == null) {
            return;
        }
        TrackEdge forward = graph.getConnection(node1, node2);
        TrackEdge backward = graph.getConnection(node2, node1);
        if (forward != null) {
            action.accept(forward, node1, node2);
        }
        if (backward != null) {
            action.accept(backward, node2, node1);
        }
    }

    private interface EdgeAction {

        void accept(TrackEdge edge, TrackNode node1, TrackNode node2);
    }
}

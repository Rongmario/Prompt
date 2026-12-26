/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;

/**
 * Where two stretches of track cross without joining, which only curves can do. A train in the
 * block on one side of a crossing holds the block on the other.
 */
public final class TrackCrossings {

    private TrackCrossings() {}

    /** A point on each of two edges, as distances from their first nodes. */
    public record Crossing(TrackGraph graph, TrackEdge edge, double position,
                           TrackGraph otherGraph, TrackEdge other, double otherPosition) {}

    private record Line(TrackGraph graph, TrackEdge edge, Vec3d[] points, AxisAlignedBB bounds) {}

    public static List<Crossing> find(Collection<TrackGraph> graphs) {
        List<Line> lines = new ArrayList<>();
        for (TrackGraph graph : graphs) {
            for (TrackNodeLocation location : graph.getNodes()) {
                TrackNode node = graph.locateNode(location);
                graph.getConnectionsFrom(node).forEach((to, edge) -> {
                    // Each pair is held twice, once from each end.
                    if (node.getNetId() < to.getNetId() && !edge.isInterDimensional()) {
                        lines.add(line(graph, edge));
                    }
                });
            }
        }

        List<Crossing> found = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line first = lines.get(i);
            for (int j = i + 1; j < lines.size(); j++) {
                Line second = lines.get(j);
                if (first.edge.getTurn() == null && second.edge.getTurn() == null
                    && first.graph == second.graph) {
                    continue;
                }
                if (first.bounds.intersects(second.bounds) && !touching(first, second)) {
                    cross(first, second, found);
                }
            }
        }
        return found;
    }

    private static Line line(TrackGraph graph, TrackEdge edge) {
        int pieces = edge.getTurn() == null ? 1 : Math.max(2, (int) Math.ceil(edge.getLength()));
        Vec3d[] points = new Vec3d[pieces + 1];
        AxisAlignedBB bounds = null;
        for (int i = 0; i <= pieces; i++) {
            Vec3d point = edge.getPosition((double) i / pieces);
            points[i] = point;
            AxisAlignedBB at = new AxisAlignedBB(point, point).grow(0.5D);
            bounds = bounds == null ? at : bounds.union(at);
        }
        return new Line(graph, edge, points, bounds);
    }

    private static boolean touching(Line first, Line second) {
        for (TrackNode node : new TrackNode[] { first.edge.node1, first.edge.node2 }) {
            Vec3d at = node.getLocation().getLocation();
            if (at.equals(second.edge.node1.getLocation().getLocation())
                || at.equals(second.edge.node2.getLocation().getLocation())) {
                return true;
            }
        }
        return false;
    }

    private static void cross(Line first, Line second, List<Crossing> found) {
        for (int i = 0; i < first.points.length - 1; i++) {
            Vec3d a = first.points[i];
            Vec3d along = first.points[i + 1].subtract(a);
            for (int j = 0; j < second.points.length - 1; j++) {
                Vec3d b = second.points[j];
                Vec3d across = second.points[j + 1].subtract(b);
                double turn = along.x * across.z - along.z * across.x;
                if (Math.abs(turn) < 1.0E-6D) {
                    continue;
                }
                double s = ((b.x - a.x) * across.z - (b.z - a.z) * across.x) / turn;
                double t = ((b.x - a.x) * along.z - (b.z - a.z) * along.x) / turn;
                if (s < 0 || s > 1 || t < 0 || t > 1
                    || Math.abs(a.y + along.y * s - (b.y + across.y * t)) > 1) {
                    continue;
                }
                found.add(new Crossing(first.graph, first.edge,
                    (i + s) / (first.points.length - 1) * first.edge.getLength(),
                    second.graph, second.edge,
                    (j + t) / (second.points.length - 1) * second.edge.getLength()));
                return;
            }
        }
    }
}

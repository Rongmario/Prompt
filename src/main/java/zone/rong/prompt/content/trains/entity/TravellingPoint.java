/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.function.DoubleConsumer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/**
 * A point that walks the track graph. One of these sits under each end of a carriage, and a
 * carriage's shape comes from where its points ended up.
 *
 * <p>Travel is told a distance and a track selector. The selector picks which way to go wherever
 * the graph branches, and the point stops when the run ends.
 */
public class TravellingPoint {

    private static final Random RANDOM = new Random();

    /** How far a following point looks ahead before it gives up and takes the first branch. */
    private static final int FOLLOW_SEARCH_DEPTH = 20;

    public @Nullable TrackNode node1;
    public @Nullable TrackNode node2;
    public @Nullable TrackEdge edge;
    public double position;

    /** Told how far ahead each curve is that a travel enters or starts on. */
    public @Nullable DoubleConsumer curveListener;
    public boolean blocked;
    /** Set by a bogey that hangs under its track. */
    public boolean upsideDown;

    /** A wheel never rolls through a portal, because the train jumps through whole. */
    boolean stopsAtPortals;

    /** Whether the last travel stopped against a portal. */
    boolean atPortal;

    public TravellingPoint() {}

    public TravellingPoint(@Nullable TrackNode node1, @Nullable TrackNode node2,
                           @Nullable TrackEdge edge, double position) {
        this.node1 = node1;
        this.node2 = node2;
        this.edge = edge;
        this.position = position;
    }

    /** Which way a driver is steering a train at a junction. */
    public enum SteerDirection {

        NONE(0),
        LEFT(-1),
        RIGHT(1);

        final float targetDot;

        SteerDirection(float targetDot) {
            this.targetDot = targetDot;
        }
    }

    /** Picks the way on at a branch. */
    public interface ITrackSelector {

        Map.Entry<TrackNode, TrackEdge> select(TrackGraph graph, boolean forward,
                                               List<Map.Entry<TrackNode, TrackEdge>> targets);
    }

    public ITrackSelector random() {
        return (graph, forward, targets) -> targets.get(RANDOM.nextInt(targets.size()));
    }

    public ITrackSelector follow(TravellingPoint other) {
        return this.follow(other, null);
    }

    /**
     * Goes whichever way reaches the other point. It takes the branch the other point is already
     * on when there is one, and otherwise searches outwards from each branch in step until one of
     * them finds it.
     */
    public ITrackSelector follow(TravellingPoint other, @Nullable Consumer<Boolean> success) {
        return (graph, forward, targets) -> {
            TrackNode target = forward ? other.node1 : other.node2;
            TrackNode secondary = forward ? other.node2 : other.node1;

            for (Map.Entry<TrackNode, TrackEdge> entry : targets) {
                if (entry.getKey() == target || entry.getKey() == secondary) {
                    if (success != null) {
                        success.accept(true);
                    }
                    return entry;
                }
            }

            List<List<Map.Entry<TrackNode, TrackEdge>>> frontiers =
                new ArrayList<>(targets.size());
            List<Set<TrackEdge>> visited = new ArrayList<>(targets.size());
            for (Map.Entry<TrackNode, TrackEdge> entry : targets) {
                List<Map.Entry<TrackNode, TrackEdge>> frontier = new ArrayList<>();
                frontier.add(entry);
                frontiers.add(frontier);
                Set<TrackEdge> seen = new HashSet<>();
                seen.add(entry.getValue());
                visited.add(seen);
            }

            for (int step = 0; step < FOLLOW_SEARCH_DEPTH; step++) {
                for (int i = 0; i < targets.size(); i++) {
                    List<Map.Entry<TrackNode, TrackEdge>> frontier = frontiers.get(i);
                    if (frontier.isEmpty()) {
                        continue;
                    }
                    Map.Entry<TrackNode, TrackEdge> current = frontier.remove(0);
                    for (Map.Entry<TrackNode, TrackEdge> next
                        : graph.getConnectionsFrom(current.getKey()).entrySet()) {
                        if (!visited.get(i).add(next.getValue())) {
                            continue;
                        }
                        if (!current.getValue().canTravelTo(next.getValue())) {
                            continue;
                        }
                        if (next.getKey() == target) {
                            if (success != null) {
                                success.accept(true);
                            }
                            return targets.get(i);
                        }
                        frontier.add(next);
                    }
                }
            }

            if (success != null) {
                success.accept(false);
            }
            return targets.get(0);
        };
    }

    /**
     * Goes whichever way the driver is leaning. The branch whose heading sits furthest to that
     * side of the current one wins, and NONE keeps to the straightest.
     */
    public ITrackSelector steer(SteerDirection direction, Vec3d upNormal) {
        return (graph, forward, targets) -> {
            if (this.edge == null) {
                return targets.get(0);
            }
            Vec3d trajectory = this.edge.getDirection(false);
            Vec3d normal = trajectory.crossProduct(upNormal);

            double closest = Double.MAX_VALUE;
            Map.Entry<TrackNode, TrackEdge> best = null;
            for (Map.Entry<TrackNode, TrackEdge> entry : targets) {
                double dot = normal.dotProduct(entry.getValue().getDirection(true));
                double diff = Math.abs(direction.targetDot - dot);
                if (diff > closest) {
                    continue;
                }
                closest = diff;
                best = entry;
            }
            return best == null ? targets.get(0) : best;
        };
    }

    /** Told about every edge point the travel crosses, and may stop the point there. */
    public interface IEdgePointListener {

        /** Returns true to leave the point standing at {@code edgePoint}. */
        boolean test(double distance, TrackEdgePoint edgePoint, TrackNode node1, TrackNode node2);
    }

    public static IEdgePointListener ignoreEdgePoints() {
        return (distance, edgePoint, node1, node2) -> false;
    }

    public double travel(TrackGraph graph, double distance, ITrackSelector trackSelector) {
        return this.travel(graph, distance, trackSelector, ignoreEdgePoints());
    }

    /**
     * Moves the point along its edge, crossing into the next one as often as the distance needs.
     * Returns how far it actually got, which is short of the distance asked for when the run ends
     * or the listener stops it at an edge point.
     */
    public double travel(TrackGraph graph, double distance, ITrackSelector trackSelector,
                         IEdgePointListener edgePointListener) {
        this.blocked = false;
        this.atPortal = false;
        if (this.edge == null || distance == 0) {
            return 0;
        }

        double edgeLength = this.edge.getLength();
        double previousPosition = this.position;
        double traveled = distance;
        double currentT = edgeLength == 0 ? 0 : this.position / edgeLength;
        this.position = this.edge.incrementT(currentT, distance) * edgeLength;

        List<Map.Entry<TrackNode, TrackEdge>> validTargets = new ArrayList<>();
        boolean forward = distance > 0;

        // How far the point had already come when this edge began, so an edge point's reported
        // distance is measured from where the travel started rather than from the edge.
        double collectedDistance =
            forward ? -previousPosition : -edgeLength + previousPosition;

        Double stoppedAt = this.edgePointsCrossed(forward, edgePointListener, previousPosition,
            collectedDistance);
        if (stoppedAt != null) {
            this.position = stoppedAt;
            return this.position - previousPosition;
        }

        if (forward) {
            while (this.position > edgeLength) {
                validTargets.clear();
                for (Map.Entry<TrackNode, TrackEdge> entry
                    : graph.getConnectionsFrom(this.node2).entrySet()) {
                    if (entry.getKey() == this.node1) {
                        continue;
                    }
                    if (!this.edge.canTravelTo(entry.getValue())) {
                        continue;
                    }
                    validTargets.add(entry);
                }

                if (validTargets.isEmpty()) {
                    traveled -= this.position - edgeLength;
                    this.position = edgeLength;
                    this.blocked = true;
                    break;
                }

                Map.Entry<TrackNode, TrackEdge> entry = validTargets.size() == 1
                    ? validTargets.get(0) : trackSelector.select(graph, true, validTargets);

                if (this.stopsAtPortals && entry.getValue().isInterDimensional()) {
                    traveled -= this.position - edgeLength;
                    this.position = edgeLength;
                    this.blocked = this.atPortal = true;
                    break;
                }

                this.node1 = this.node2;
                this.node2 = entry.getKey();
                this.edge = entry.getValue();
                this.position -= edgeLength;
                collectedDistance += edgeLength;

                stoppedAt =
                    this.edgePointsCrossed(true, edgePointListener, 0, collectedDistance);
                if (stoppedAt != null) {
                    traveled -= this.position;
                    this.position = stoppedAt;
                    traveled += this.position;
                    break;
                }

                edgeLength = this.edge.getLength();
            }
        } else {
            while (this.position < 0) {
                validTargets.clear();
                for (Map.Entry<TrackNode, TrackEdge> entry
                    : graph.getConnectionsFrom(this.node1).entrySet()) {
                    if (entry.getKey() == this.node2) {
                        continue;
                    }
                    TrackEdge incoming = graph.getConnection(entry.getKey(), this.node1);
                    if (incoming == null || !incoming.canTravelTo(this.edge)) {
                        continue;
                    }
                    validTargets.add(entry);
                }

                if (validTargets.isEmpty()) {
                    traveled -= this.position;
                    this.position = 0;
                    this.blocked = true;
                    break;
                }

                Map.Entry<TrackNode, TrackEdge> entry = validTargets.size() == 1
                    ? validTargets.get(0) : trackSelector.select(graph, false, validTargets);

                if (this.stopsAtPortals && entry.getValue().isInterDimensional()) {
                    traveled -= this.position;
                    this.position = 0;
                    this.blocked = this.atPortal = true;
                    break;
                }

                this.node2 = this.node1;
                this.node1 = entry.getKey();
                this.edge = graph.getConnection(this.node1, this.node2);
                collectedDistance += edgeLength;
                edgeLength = this.edge == null ? 0 : this.edge.getLength();
                this.position += edgeLength;

                stoppedAt = this.edgePointsCrossed(false, edgePointListener, edgeLength,
                    collectedDistance);
                if (stoppedAt != null) {
                    traveled -= this.position;
                    this.position = stoppedAt;
                    traveled += this.position;
                    break;
                }
            }
        }

        return traveled;
    }

    /**
     * Reports every edge point between the previous position and the current one, in the order
     * they are passed, and returns where the listener stopped the point.
     */
    private @Nullable Double edgePointsCrossed(boolean forward, IEdgePointListener listener,
                                               double previousPosition, double totalDistance) {
        if (this.curveListener != null && this.edge != null && this.edge.getTurn() != null
            && this.edge.getTurn().slowsTrains()) {
            this.curveListener.accept(Math.max(0, totalDistance));
        }
        if (this.edge == null || this.node1 == null || this.node2 == null) {
            return null;
        }
        double from = forward ? previousPosition : this.position;
        double to = forward ? this.position : previousPosition;

        List<TrackEdgePoint> points = this.edge.getEdgeData().getPoints();
        double length = this.edge.getLength();

        for (int i = 0; i < points.size(); i++) {
            TrackEdgePoint point = points.get(forward ? i : points.size() - i - 1);
            double locationOn = point.getLocationOn(this.edge);
            if (forward ? locationOn < from || locationOn >= to
                : locationOn <= from || locationOn > to) {
                continue;
            }
            double distance = forward ? locationOn : length - locationOn;
            TrackNode first = forward ? this.node1 : this.node2;
            TrackNode second = forward ? this.node2 : this.node1;
            if (listener.test(totalDistance + distance, point, first, second)) {
                return locationOn;
            }
        }

        return null;
    }

    /** Turns the point around, so what was ahead of it is now behind. */
    public void reverse(TrackGraph graph) {
        if (this.edge == null) {
            return;
        }
        TrackNode swapped = this.node1;
        this.node1 = this.node2;
        this.node2 = swapped;
        this.position = this.edge.getLength() - this.position;
        this.edge = graph.getConnection(this.node1, this.node2);
    }

    public Vec3d getPosition() {
        return this.getPositionWithOffset(0);
    }

    /** Where the point is, lifted off the rail by the track's own up direction. */
    public Vec3d getPositionWithOffset(double offset) {
        if (this.edge == null) {
            return Vec3d.ZERO;
        }
        double length = this.edge.getLength();
        double t = length == 0 ? 0 : (this.position + offset) / length;
        Vec3d normal = this.edge.getNormal(t);
        return this.edge.getPosition(t).add(this.upsideDown ? normal.scale(-1) : normal);
    }

    public void migrateTo(List<TrackGraphLocation> locations) {
        TrackGraphLocation location = locations.remove(0);
        TrackGraph graph = location.graph;
        this.node1 = graph.locateNode(location.node1);
        this.node2 = graph.locateNode(location.node2);
        this.position = location.position;
        this.edge = graph.getConnection(this.node1, this.node2);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.node1 == null || this.node2 == null) {
            return tag;
        }
        tag.setTag("Node1", this.node1.getLocation().write());
        tag.setTag("Node2", this.node2.getLocation().write());
        tag.setDouble("Position", this.position);
        return tag;
    }

    public static TravellingPoint read(NBTTagCompound tag, @Nullable TrackGraph graph) {
        if (graph == null || !tag.hasKey("Node1")) {
            return new TravellingPoint();
        }
        TrackNode node1 =
            graph.locateNode(TrackNodeLocation.read(tag.getCompoundTag("Node1")));
        TrackNode node2 =
            graph.locateNode(TrackNodeLocation.read(tag.getCompoundTag("Node2")));
        if (node1 == null || node2 == null) {
            return new TravellingPoint();
        }
        return new TravellingPoint(node1, node2, graph.getConnection(node1, node2),
            tag.getDouble("Position"));
    }
}

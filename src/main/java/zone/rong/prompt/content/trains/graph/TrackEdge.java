/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import net.minecraft.util.math.Vec3d;

/**
 * A straight run of track between two nodes, in one direction. Each pair of nodes carries two
 * edges, one each way, so a direction of travel always has an edge of its own.
 *
 * <p>Create's edges may also be bezier curves. Curves are not ported, so an edge is a straight
 * line and the position along it is a plain interpolation. See {@code docs/divergences.md}.
 */
public class TrackEdge {

    public final TrackNode node1;
    public final TrackNode node2;

    private EdgeData edgeData;

    public TrackEdge(TrackNode node1, TrackNode node2) {
        this.node1 = node1;
        this.node2 = node2;
        this.edgeData = new EdgeData(this);
    }

    /** The stations, signals and observers standing on this edge, and the signal block it is in. */
    public EdgeData getEdgeData() {
        return this.edgeData;
    }

    public void setEdgeData(EdgeData edgeData) {
        this.edgeData = edgeData;
    }

    public double getLength() {
        return this.node1.getLocation().getLocation()
            .distanceTo(this.node2.getLocation().getLocation());
    }

    /**
     * The heading of travel, which on a straight edge is the same at both ends. Create reads it
     * near whichever end the flag names, because a curve turns along the way.
     */
    public Vec3d getDirection(boolean fromFirst) {
        Vec3d from = this.node1.getLocation().getLocation();
        Vec3d to = this.node2.getLocation().getLocation();
        return to.subtract(from).normalize();
    }

    public Vec3d getDirectionAt(double t) {
        return this.getDirection(true);
    }

    public Vec3d getPosition(double t) {
        Vec3d from = this.node1.getLocation().getLocation();
        Vec3d to = this.node2.getLocation().getLocation();
        return from.add(to.subtract(from).scale(t));
    }

    public Vec3d getNormal(double t) {
        return this.node1.getNormal();
    }

    /** How far along this edge travelling {@code distance} blocks from {@code currentT} lands. */
    public double incrementT(double currentT, double distance) {
        double length = this.getLength();
        return currentT + distance / (length == 0 ? 1 : length);
    }

    /**
     * Whether a train leaving this edge can carry on along {@code other} without a sharp turn.
     *
     * <p>Create allows about thirty degrees, since its curves bend before the join. Every edge here
     * is straight, so a switch meets the line it leaves at forty five degrees and nothing shallower
     * exists on the half block grid nodes sit on. The limit is widened to that, which leaves the
     * ninety degree turn at a crossing or a diagonal fork refused. See {@code docs/divergences.md}.
     */
    public boolean canTravelTo(TrackEdge other) {
        return this.getDirection(false).dotProduct(other.getDirection(true)) > 0.7D;
    }
}

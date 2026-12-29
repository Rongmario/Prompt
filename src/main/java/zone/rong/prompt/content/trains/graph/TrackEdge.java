/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import zone.rong.prompt.content.trains.track.TrackMaterial;
import javax.annotation.Nullable;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.trains.track.BezierConnection;
import net.minecraft.util.math.Vec3d;

/**
 * A run of track between two nodes, in one direction. Each pair of nodes carries two edges, one
 * each way, so a direction of travel always has an edge of its own. The run is a straight line
 * unless it carries a curve.
 */
public class TrackEdge {

    public final TrackNode node1;
    public final TrackNode node2;

    private final @Nullable BezierConnection turn;
    private final TrackMaterial material;
    private EdgeData edgeData;

    public TrackEdge(TrackNode node1, TrackNode node2) {
        this(node1, node2, null);
    }

    public TrackEdge(TrackNode node1, TrackNode node2, @Nullable BezierConnection turn) {
        this(node1, node2, turn, turn == null ? TrackMaterial.ANDESITE : turn.material);
    }

    public TrackEdge(TrackNode node1, TrackNode node2, @Nullable BezierConnection turn,
                     TrackMaterial material) {
        this.material = material;
        this.node1 = node1;
        this.node2 = node2;
        this.turn = turn;
        this.edgeData = new EdgeData(this);
    }

    public TrackMaterial getMaterial() {
        return this.material;
    }

    public @Nullable BezierConnection getTurn() {
        return this.turn;
    }

    /** The stations, signals and observers standing on this edge, and the signal block it is in. */
    public EdgeData getEdgeData() {
        return this.edgeData;
    }

    public void setEdgeData(EdgeData edgeData) {
        this.edgeData = edgeData;
    }

    /** Whether this edge passes through a portal. It has no length. */
    public boolean isInterDimensional() {
        return this.node1.getLocation().getDimension() != this.node2.getLocation().getDimension();
    }

    public double getLength() {
        if (this.isInterDimensional()) {
            return 0;
        }
        return this.turn != null ? this.turn.getLength()
            : this.node1.getLocation().getLocation()
                .distanceTo(this.node2.getLocation().getLocation());
    }

    /** The heading of travel near whichever end the flag names. A curve turns along the way. */
    public Vec3d getDirection(boolean fromFirst) {
        return this.getPosition(fromFirst ? 0.25D : 1)
            .subtract(this.getPosition(fromFirst ? 0 : 0.75D))
            .normalize();
    }

    public Vec3d getPosition(double t) {
        if (this.turn != null) {
            return this.turn.getPosition(MathHelper.clamp(t, 0, 1));
        }
        Vec3d from = this.node1.getLocation().getLocation();
        Vec3d to = this.node2.getLocation().getLocation();
        return from.add(to.subtract(from).scale(t));
    }

    public Vec3d getNormal(double t) {
        return this.turn != null ? this.turn.getNormal(MathHelper.clamp(t, 0, 1))
            : this.node1.getNormal();
    }

    /** How far along this edge travelling {@code distance} blocks from {@code currentT} lands. */
    public double incrementT(double currentT, double distance) {
        double length = this.getLength();
        double step = distance / (length == 0 ? 1 : length);
        return this.turn != null && Math.abs(distance) <= 5
            ? this.turn.incrementT(currentT, step) : currentT + step;
    }

    /**
     * Whether a train leaving this edge can carry on along {@code other} without a sharp turn.
     *
     * <p>Create allows about thirty degrees, since its curves bend before the join. Every edge here
     * is straight, so a switch meets the line it leaves at forty five degrees and nothing shallower
     * exists on the half block grid nodes sit on. The limit is widened to that, which leaves the
     * ninety degree turn at a crossing or a diagonal fork refused.
     */
    public boolean canTravelTo(TrackEdge other) {
        if (this.isInterDimensional() || other.isInterDimensional()) {
            return true;
        }
        return this.getDirection(false).dotProduct(other.getDirection(true)) > 0.7D;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Where one wheel point was when its graph stopped existing, so the point can be put back on
 * track once a graph covers the same ground again.
 *
 * <p>The quick case is the same two nodes turning up in the new graph. Failing that the point is
 * matched by position: an edge running the same way that passes through where the point was.
 */
public class TrainMigration {

    private static final double SEARCH_RADIUS_SQR = 32 * 32;

    /** How close a found edge has to pass to the remembered position to count. */
    private static final float TOLERANCE = 1 / 64.0F;

    private TrackNodeLocation location1;
    private TrackNodeLocation location2;
    private double positionOnOldEdge;
    private Vec3d fallback;

    private TrainMigration() {}

    public TrainMigration(TravellingPoint point) {
        double t = point.position / point.edge.getLength();
        this.fallback = point.edge.getPosition(t);
        this.positionOnOldEdge = point.position;
        this.location1 = point.node1.getLocation();
        this.location2 = point.node2.getLocation();
    }

    public @Nullable TrackGraphLocation tryMigratingTo(TrackGraph graph) {
        TrackNode node1 = graph.locateNode(this.location1);
        TrackNode node2 = graph.locateNode(this.location2);
        if (node1 != null && node2 != null && graph.getConnection(node1, node2) != null) {
            return this.locationIn(graph, this.location1, this.location2, this.positionOnOldEdge);
        }

        Vec3d previousDirection =
            this.location2.getLocation().subtract(this.location1.getLocation()).normalize();

        for (TrackNodeLocation candidate : graph.getNodes()) {
            Vec3d nodeVec = candidate.getLocation();
            if (nodeVec.squareDistanceTo(this.fallback) > SEARCH_RADIUS_SQR) {
                continue;
            }
            TrackNode from = graph.locateNode(candidate);
            for (Map.Entry<TrackNode, TrackEdge> entry
                : graph.getConnectionsFrom(from).entrySet()) {
                TrackEdge edge = entry.getValue();
                if (edge.getTurn() != null) {
                    continue;
                }
                Vec3d direction = edge.getDirection(true);
                if (Math.abs(direction.dotProduct(previousDirection) - 1) > 1.0E-4D) {
                    continue;
                }
                Vec3d hit = VecHelper.intersectSphere(nodeVec, direction, this.fallback, TOLERANCE);
                if (hit == null) {
                    continue;
                }
                double position = hit.distanceTo(nodeVec) - TOLERANCE;
                if (Double.isNaN(position) || position < 0 || position > edge.getLength()) {
                    continue;
                }
                return this.locationIn(graph, candidate, entry.getKey().getLocation(), position);
            }
        }

        return null;
    }

    private TrackGraphLocation locationIn(TrackGraph graph, TrackNodeLocation node1,
                                          TrackNodeLocation node2, double position) {
        TrackGraphLocation location = new TrackGraphLocation();
        location.graph = graph;
        location.node1 = node1;
        location.node2 = node2;
        location.position = position;
        return location;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Node1", this.location1.write());
        tag.setTag("Node2", this.location2.write());
        tag.setDouble("Position", this.positionOnOldEdge);
        tag.setDouble("X", this.fallback.x);
        tag.setDouble("Y", this.fallback.y);
        tag.setDouble("Z", this.fallback.z);
        return tag;
    }

    public static TrainMigration read(NBTTagCompound tag) {
        TrainMigration migration = new TrainMigration();
        migration.location1 = TrackNodeLocation.read(tag.getCompoundTag("Node1"));
        migration.location2 = TrackNodeLocation.read(tag.getCompoundTag("Node2"));
        migration.positionOnOldEdge = tag.getDouble("Position");
        migration.fallback =
            new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
        return migration;
    }
}

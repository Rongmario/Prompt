/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.trains.entity.TravellingPoint.ITrackSelector;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;

/**
 * Where a train is going, and how it gets there.
 *
 * <p>With a path set, the train takes the edge the path names at every junction and brakes so it
 * stops at the far end. With none, the driver steers and the train keeps whatever throttle it was
 * given.
 *
 * <p>Create finds the path by searching the graph for a station. Prompt has no stations yet, so
 * the path is handed in from outside and the search arrives with them.
 */
public class Navigation {

    private static final Vec3d UP = new Vec3d(0, 1, 0);

    public final Train train;

    public double distanceToDestination;
    public double distanceStartedAt;
    public boolean destinationBehindTrain;

    /** The edges still to take, as node pairs, in order. Consumed as the train crosses them. */
    private final List<TrackNode[]> currentPath = new ArrayList<>();

    public Navigation(Train train) {
        this.train = train;
    }

    public boolean isActive() {
        return !this.currentPath.isEmpty() || this.distanceToDestination > 0;
    }

    /**
     * Brakes so the train comes to rest at the end of its path, and gives up on the path once it
     * has run out of track to cross.
     */
    public void tick() {
        if (!this.isActive()) {
            return;
        }

        double acceleration = this.train.acceleration();
        double brakingDistance = (this.train.speed * this.train.speed) / (2 * acceleration);
        double speedMod = this.destinationBehindTrain ? -1 : 1;

        if (this.distanceToDestination <= brakingDistance + Math.abs(this.train.speed)) {
            this.train.targetSpeed = 0;
            if (this.distanceToDestination < 0.125D) {
                this.arrive();
                return;
            }
        } else {
            this.train.targetSpeed = this.train.maxSpeed() * speedMod * this.train.throttle;
        }

        this.train.approachTargetSpeed(1);
    }

    /** Takes the distance just travelled off what is left to the destination. */
    public void travelled(double distance) {
        if (!this.isActive()) {
            return;
        }
        this.distanceToDestination -= this.destinationBehindTrain ? -distance : distance;
        if (this.distanceToDestination < 0) {
            this.distanceToDestination = 0;
        }
    }

    /** Starts along a path of node pairs, the first of which leaves the train's leading edge. */
    public void startNavigation(List<TrackNode[]> path, double distance, boolean behindTrain) {
        this.currentPath.clear();
        this.currentPath.addAll(path);
        this.distanceToDestination = distance;
        this.distanceStartedAt = distance;
        this.destinationBehindTrain = behindTrain;
        this.train.status.successfulNavigation();
    }

    public void cancelNavigation() {
        this.distanceToDestination = 0;
        this.currentPath.clear();
    }

    private void arrive() {
        this.train.speed = 0;
        this.train.targetSpeed = 0;
        this.cancelNavigation();
    }

    /**
     * How a free end of the train chooses at a junction: along the path when there is one, and
     * otherwise whichever way the driver is leaning.
     */
    public ITrackSelector control(TravellingPoint point) {
        if (this.currentPath.isEmpty()) {
            return point.steer(this.train.manualSteer, UP);
        }
        return (graph, forward, targets) -> this.navigateOptions(graph, targets);
    }

    private Map.Entry<TrackNode, TrackEdge> navigateOptions(TrackGraph graph,
                                                            List<Map.Entry<TrackNode, TrackEdge>> options) {
        if (this.currentPath.isEmpty()) {
            return options.get(0);
        }
        TrackNode[] nodes = this.currentPath.get(0);
        TrackEdge target = graph.getConnection(nodes[0], nodes[1]);
        for (Map.Entry<TrackNode, TrackEdge> entry : options) {
            if (entry.getValue() != target) {
                continue;
            }
            this.currentPath.remove(0);
            return entry;
        }
        // The path no longer fits the graph, so it is abandoned rather than followed blindly.
        this.train.status.failedNavigation();
        this.cancelNavigation();
        return options.get(0);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("DistanceToDestination", this.distanceToDestination);
        tag.setDouble("DistanceStartedAt", this.distanceStartedAt);
        tag.setBoolean("BehindTrain", this.destinationBehindTrain);
        NBTTagList pathList = new NBTTagList();
        for (TrackNode[] nodes : this.currentPath) {
            NBTTagCompound pair = new NBTTagCompound();
            pair.setTag("Node1", nodes[0].getLocation().write());
            pair.setTag("Node2", nodes[1].getLocation().write());
            pathList.appendTag(pair);
        }
        tag.setTag("Path", pathList);
        return tag;
    }

    public void read(NBTTagCompound tag, @Nullable TrackGraph graph) {
        this.distanceToDestination = tag.getDouble("DistanceToDestination");
        this.distanceStartedAt = tag.getDouble("DistanceStartedAt");
        this.destinationBehindTrain = tag.getBoolean("BehindTrain");
        this.currentPath.clear();
        if (graph == null) {
            return;
        }
        NBTTagList pathList = tag.getTagList("Path", 10);
        for (int i = 0; i < pathList.tagCount(); i++) {
            NBTTagCompound pair = pathList.getCompoundTagAt(i);
            TrackNode node1 = graph.locateNode(
                TrackNodeLocation.read(pair.getCompoundTag("Node1")));
            TrackNode node2 = graph.locateNode(
                TrackNodeLocation.read(pair.getCompoundTag("Node2")));
            if (node1 == null || node2 == null) {
                this.currentPath.clear();
                return;
            }
            this.currentPath.add(new TrackNode[] { node1, node2 });
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Something standing on a track edge: a station, a signal or an observer.
 *
 * <p>A point belongs to the edge between two nodes and sits a fixed distance along it. Both
 * directions of that edge see the same point, which is why {@link #isPrimary} exists: it says
 * which way round a caller is looking at it, so a signal can hold a state per side.
 */
public abstract class TrackEdgePoint {

    public @Nullable UUID id;

    /** The two ends of the edge this point sits on, in the order it was placed. */
    public TrackNodeLocation[] edgeLocation = new TrackNodeLocation[2];

    public double position;

    private @Nullable EdgePointType<?> type;

    public void setId(UUID id) {
        this.id = id;
    }

    public @Nullable UUID getId() {
        return this.id;
    }

    public void setType(EdgePointType<?> type) {
        this.type = type;
    }

    public @Nullable EdgePointType<?> getType() {
        return this.type;
    }

    /** Whether a second block entity may target the same spot and share this point. */
    public abstract boolean canMerge();

    public boolean canCoexistWith(EdgePointType<?> otherType, boolean front) {
        return false;
    }

    /** The point's block entity is gone or its track was rebuilt. */
    public abstract void invalidate(World world);

    protected void invalidateAt(World world, BlockPos blockEntityPos) {
        TrackTargetingBehaviour<?> behaviour =
            BlockEntityBehaviour.get(world, blockEntityPos, TrackTargetingBehaviour.TYPE);
        if (behaviour == null) {
            return;
        }
        NBTTagCompound migrationData = new NBTTagCompound();
        this.write(migrationData);
        behaviour.invalidateEdgePoint(migrationData);
    }

    public abstract void blockEntityAdded(SmartBlockEntity blockEntity, boolean front);

    public abstract void blockEntityRemoved(BlockPos blockEntityPos, boolean front);

    public void onRemoved(TrackGraph graph) {}

    public void setLocation(TrackNodeLocation node1, TrackNodeLocation node2, double position) {
        this.edgeLocation[0] = node1;
        this.edgeLocation[1] = node2;
        this.position = position;
    }

    /** Where this point sits along {@code edge}, measured from that edge's own first node. */
    public double getLocationOn(TrackEdge edge) {
        return this.isPrimary(edge.node1) ? edge.getLength() - this.position : this.position;
    }

    public boolean canNavigateVia(TrackNode side) {
        return true;
    }

    public boolean isPrimary(TrackNode node1) {
        return this.edgeLocation[1] != null && this.edgeLocation[1].equals(node1.getLocation());
    }

    public void tick(TrackGraph graph, boolean preTrains) {}

    protected void removeFromAllGraphs() {
        for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
            if (this.type != null && graph.removePoint(this.type, this.id) != null) {
                return;
            }
        }
    }

    public void read(NBTTagCompound tag, boolean migration) {
        if (migration) {
            return;
        }
        this.id = tag.getUniqueId("Id");
        this.position = tag.getDouble("Position");
        this.edgeLocation[0] = TrackNodeLocation.read(tag.getCompoundTag("Edge1"));
        this.edgeLocation[1] = TrackNodeLocation.read(tag.getCompoundTag("Edge2"));
    }

    public void write(NBTTagCompound tag) {
        if (this.id != null) {
            tag.setUniqueId("Id", this.id);
        }
        tag.setDouble("Position", this.position);
        if (this.edgeLocation[0] != null) {
            tag.setTag("Edge1", this.edgeLocation[0].write());
        }
        if (this.edgeLocation[1] != null) {
            tag.setTag("Edge2", this.edgeLocation[1].write());
        }
    }
}

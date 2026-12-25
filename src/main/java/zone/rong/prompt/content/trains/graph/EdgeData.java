/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/**
 * What sits on one edge: the points along it, in order, and which signal block the edge belongs to
 * when no signal boundary splits it.
 *
 * <p>A passive group means the edge has never been reached by a signal, so it falls back to the
 * graph's own group. Null means boundaries do split the edge, and each stretch between them is
 * asked for separately.
 *
 * <p>Create also tracks where bezier curves cross one another here. Prompt has no curves, so a
 * crossing is a graph node and needs no extra bookkeeping. See {@code docs/divergences.md}.
 */
public class EdgeData {

    public static final UUID PASSIVE_GROUP = new UUID(0, 0);

    private final TrackEdge edge;
    private final List<TrackEdgePoint> points = new ArrayList<>();

    private @Nullable UUID singleSignalGroup = PASSIVE_GROUP;

    public EdgeData(TrackEdge edge) {
        this.edge = edge;
    }

    public boolean hasSignalBoundaries() {
        return this.singleSignalGroup == null;
    }

    public @Nullable UUID getSingleSignalGroup() {
        return this.singleSignalGroup;
    }

    public void setSingleSignalGroup(@Nullable UUID group) {
        this.singleSignalGroup = group;
    }

    public boolean hasPoints() {
        return !this.points.isEmpty();
    }

    public List<TrackEdgePoint> getPoints() {
        return this.points;
    }

    /** The group an edge with no boundaries on it belongs to. */
    public @Nullable UUID getEffectiveEdgeGroupId(TrackGraph graph) {
        if (this.singleSignalGroup == null) {
            return null;
        }
        return this.singleSignalGroup.equals(PASSIVE_GROUP) ? graph.id : this.singleSignalGroup;
    }

    /** The group that covers {@code position}, walking the boundaries from the first node. */
    public @Nullable UUID getGroupAtPosition(TrackGraph graph, double position) {
        if (!this.hasSignalBoundaries()) {
            return this.getEffectiveEdgeGroupId(graph);
        }
        SignalBoundary first = this.next(EdgePointType.SIGNAL, 0);
        if (first == null) {
            return null;
        }
        UUID current = first.getGroup(this.edge.node1);
        for (TrackEdgePoint point : this.points) {
            if (!(point instanceof SignalBoundary boundary)) {
                continue;
            }
            if (boundary.getLocationOn(this.edge) >= position) {
                return current;
            }
            current = boundary.getGroup(this.edge.node2);
        }
        return current;
    }

    public void addPoint(TrackEdgePoint point) {
        if (this.points.contains(point)) {
            return;
        }
        if (point.getType() == EdgePointType.SIGNAL) {
            this.singleSignalGroup = null;
        }
        double location = point.getLocationOn(this.edge);
        int index = 0;
        while (index < this.points.size()
            && this.points.get(index).getLocationOn(this.edge) <= location) {
            index++;
        }
        this.points.add(index, point);
    }

    public void removePoint(TrackEdgePoint point) {
        this.points.remove(point);
        if (point.getType() == EdgePointType.SIGNAL) {
            this.singleSignalGroup =
                this.next(EdgePointType.SIGNAL, 0) == null ? PASSIVE_GROUP : null;
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends TrackEdgePoint> @Nullable T next(EdgePointType<T> type, double minPosition) {
        for (TrackEdgePoint point : this.points) {
            if (point.getType() == type && point.getLocationOn(this.edge) > minPosition) {
                return (T) point;
            }
        }
        return null;
    }

    public @Nullable TrackEdgePoint next(double minPosition) {
        for (TrackEdgePoint point : this.points) {
            if (point.getLocationOn(this.edge) > minPosition) {
                return point;
            }
        }
        return null;
    }

    public <T extends TrackEdgePoint> @Nullable T get(EdgePointType<T> type, double exactPosition) {
        T next = this.next(type, exactPosition - 0.5D);
        if (next != null && Math.abs(next.getLocationOn(this.edge) - exactPosition) < 1.0E-5D) {
            return next;
        }
        return null;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (PASSIVE_GROUP.equals(this.singleSignalGroup)) {
            tag.setBoolean("PassiveGroup", true);
        } else if (this.singleSignalGroup != null) {
            tag.setUniqueId("SignalGroup", this.singleSignalGroup);
        }

        if (this.hasPoints()) {
            NBTTagList list = new NBTTagList();
            for (TrackEdgePoint point : this.points) {
                NBTTagCompound pointTag = new NBTTagCompound();
                pointTag.setUniqueId("Id", point.getId());
                pointTag.setString("Type", point.getType().getId().toString());
                list.appendTag(pointTag);
            }
            tag.setTag("Points", list);
        }
        return tag;
    }

    public static EdgeData read(NBTTagCompound tag, TrackEdge edge, TrackGraph graph) {
        EdgeData data = new EdgeData(edge);
        if (tag.hasUniqueId("SignalGroup")) {
            data.singleSignalGroup = tag.getUniqueId("SignalGroup");
        } else if (!tag.getBoolean("PassiveGroup")) {
            data.singleSignalGroup = null;
        }

        NBTTagList list = tag.getTagList("Points", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound pointTag = list.getCompoundTagAt(i);
            EdgePointType<?> type =
                EdgePointType.get(new ResourceLocation(pointTag.getString("Type")));
            if (type == null || !pointTag.hasUniqueId("Id")) {
                continue;
            }
            TrackEdgePoint point = graph.getPoint(type, pointTag.getUniqueId("Id"));
            if (point != null) {
                data.points.add(point);
            }
        }
        return data;
    }
}

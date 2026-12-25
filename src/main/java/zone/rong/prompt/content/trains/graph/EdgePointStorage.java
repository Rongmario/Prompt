/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/** Every edge point on one graph, kept by type and then by id. */
public class EdgePointStorage {

    private final Map<EdgePointType<?>, Map<UUID, TrackEdgePoint>> pointsByType =
        new IdentityHashMap<>();

    public Map<UUID, TrackEdgePoint> getMap(EdgePointType<?> type) {
        return this.pointsByType.computeIfAbsent(type, key -> new HashMap<>());
    }

    public void put(EdgePointType<?> type, TrackEdgePoint point) {
        this.getMap(type).put(point.getId(), point);
    }

    @SuppressWarnings("unchecked")
    public <T extends TrackEdgePoint> @Nullable T get(EdgePointType<T> type, UUID id) {
        return (T) this.getMap(type).get(id);
    }

    @SuppressWarnings("unchecked")
    public <T extends TrackEdgePoint> @Nullable T remove(EdgePointType<T> type, UUID id) {
        return (T) this.getMap(type).remove(id);
    }

    @SuppressWarnings("unchecked")
    public <T extends TrackEdgePoint> Collection<T> values(EdgePointType<T> type) {
        return (Collection<T>) new ArrayList<>(this.getMap(type).values());
    }

    public void tick(TrackGraph graph, boolean preTrains) {
        for (Map<UUID, TrackEdgePoint> map : this.pointsByType.values()) {
            for (TrackEdgePoint point : new ArrayList<>(map.values())) {
                point.tick(graph, preTrains);
            }
        }
    }

    /** Hands every point to {@code other}, which is how two graphs become one. */
    public void transferAll(EdgePointStorage other) {
        this.pointsByType.forEach((type, map) -> other.getMap(type).putAll(map));
        this.pointsByType.clear();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        this.pointsByType.forEach((type, map) -> {
            NBTTagList list = new NBTTagList();
            for (TrackEdgePoint point : map.values()) {
                NBTTagCompound pointTag = new NBTTagCompound();
                point.write(pointTag);
                list.appendTag(pointTag);
            }
            tag.setTag(type.getId().toString(), list);
        });
        return tag;
    }

    public void read(NBTTagCompound tag) {
        for (EdgePointType<?> type : EdgePointType.TYPES.values()) {
            NBTTagList list = tag.getTagList(type.getId().toString(), 10);
            Map<UUID, TrackEdgePoint> map = this.getMap(type);
            for (int i = 0; i < list.tagCount(); i++) {
                TrackEdgePoint point = type.create();
                point.read(list.getCompoundTagAt(i), false);
                if (point.getId() != null) {
                    map.put(point.getId(), point);
                }
            }
        }
    }

    public List<TrackEdgePoint> all() {
        List<TrackEdgePoint> list = new ArrayList<>();
        this.pointsByType.values().forEach(map -> list.addAll(map.values()));
        return list;
    }
}

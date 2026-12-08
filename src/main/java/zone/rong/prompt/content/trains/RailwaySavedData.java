/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import zone.rong.prompt.content.trains.graph.TrackGraph;

/** Where the track networks live between sessions. */
public class RailwaySavedData extends WorldSavedData {

    private static final String NAME = "create_tracks";

    private Map<UUID, TrackGraph> trackNetworks = new HashMap<>();

    public RailwaySavedData() {
        super(NAME);
    }

    public RailwaySavedData(String name) {
        super(name);
    }

    public static RailwaySavedData load(World world) {
        MapStorage storage = world.getMapStorage();
        if (storage == null) {
            return new RailwaySavedData();
        }
        RailwaySavedData data =
            (RailwaySavedData) storage.getOrLoadData(RailwaySavedData.class, NAME);
        if (data == null) {
            data = new RailwaySavedData();
            storage.setData(NAME, data);
        }
        return data;
    }

    public Map<UUID, TrackGraph> getTrackNetworks() {
        return this.trackNetworks;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.trackNetworks = new HashMap<>();
        NBTTagList graphList = tag.getTagList("RailGraphs", 10);
        for (int i = 0; i < graphList.tagCount(); i++) {
            TrackGraph graph = TrackGraph.read(graphList.getCompoundTagAt(i));
            this.trackNetworks.put(graph.id, graph);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList graphList = new NBTTagList();
        for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
            graphList.appendTag(graph.write());
        }
        tag.setTag("RailGraphs", graphList);
        return tag;
    }
}

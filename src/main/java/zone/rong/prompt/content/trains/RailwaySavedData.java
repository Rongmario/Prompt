/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;

/** Where the track networks live between sessions. */
public class RailwaySavedData extends WorldSavedData {

    private static final String NAME = "prompt_tracks";

    private Map<UUID, TrackGraph> trackNetworks = new HashMap<>();
    private Map<UUID, SignalEdgeGroup> signalEdgeGroups = new HashMap<>();

    /** Held between load and the manager asking for them, because the graphs have to go first. */
    private NBTTagList trainList = new NBTTagList();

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

    public Map<UUID, SignalEdgeGroup> getSignalEdgeGroups() {
        return this.signalEdgeGroups;
    }

    /**
     * Trains are read after the graphs, because a train's wheel points are looked up in the graph
     * it was saved on. A train whose graph or bogeys no longer exist is dropped.
     */
    public Map<UUID, Train> readTrains(Map<UUID, TrackGraph> trackNetworks) {
        Map<UUID, Train> trains = new HashMap<>();
        for (int i = 0; i < this.trainList.tagCount(); i++) {
            Train train = Train.read(this.trainList.getCompoundTagAt(i), trackNetworks);
            if (train != null) {
                trains.put(train.id, train);
            }
        }
        this.trainList = new NBTTagList();
        return trains;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.trackNetworks = new HashMap<>();
        NBTTagList graphList = tag.getTagList("RailGraphs", 10);
        for (int i = 0; i < graphList.tagCount(); i++) {
            TrackGraph graph = TrackGraph.read(graphList.getCompoundTagAt(i));
            this.trackNetworks.put(graph.id, graph);
        }
        this.signalEdgeGroups = new HashMap<>();
        NBTTagList groupList = tag.getTagList("SignalBlocks", 10);
        for (int i = 0; i < groupList.tagCount(); i++) {
            SignalEdgeGroup group = SignalEdgeGroup.read(groupList.getCompoundTagAt(i));
            this.signalEdgeGroups.put(group.id, group);
        }

        this.trainList = tag.getTagList("Trains", 10);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList graphList = new NBTTagList();
        for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
            graphList.appendTag(graph.write());
        }
        tag.setTag("RailGraphs", graphList);

        NBTTagList trains = new NBTTagList();
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            trains.appendTag(train.write());
        }
        tag.setTag("Trains", trains);

        NBTTagList groupList = new NBTTagList();
        for (SignalEdgeGroup group : GlobalRailwayManager.get().getSignalEdgeGroups().values()) {
            groupList.appendTag(group.write());
        }
        tag.setTag("SignalBlocks", groupList);
        return tag;
    }
}

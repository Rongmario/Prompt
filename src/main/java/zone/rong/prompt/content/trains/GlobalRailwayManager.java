/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains;

import zone.rong.prompt.content.trains.signal.TrackCrossings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/**
 * Owns every track network on the server, and is what the track blocks talk to.
 *
 * <p>Create keeps one instance per side on its mod class. There is nothing on the client that reads
 * the graph until a carriage does, so this one is server side only and the single instance lives
 * here.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class GlobalRailwayManager {

    /** Null until looked for, and again whenever track changes. */
    private @Nullable List<TrackCrossings.Crossing> crossings;

    private static final GlobalRailwayManager INSTANCE = new GlobalRailwayManager();

    private Map<UUID, TrackGraph> trackNetworks = new HashMap<>();
    private Map<UUID, Train> trains = new HashMap<>();

    /** The trains again, split so the one that has waited longest at a signal ticks first. */
    private final List<Train> waitingTrains = new ArrayList<>();
    private final List<Train> movingTrains = new ArrayList<>();

    private Map<UUID, SignalEdgeGroup> signalEdgeGroups = new HashMap<>();
    private @Nullable RailwaySavedData savedData;

    private GlobalRailwayManager() {}

    public static GlobalRailwayManager get() {
        return INSTANCE;
    }

    public Collection<TrackGraph> getTrackNetworks() {
        return this.trackNetworks.values();
    }

    public Map<UUID, SignalEdgeGroup> getSignalEdgeGroups() {
        return this.signalEdgeGroups;
    }

    public Collection<Train> getTrains() {
        return this.trains.values();
    }

    public @Nullable Train getTrain(UUID id) {
        return this.trains.get(id);
    }

    public void addTrain(Train train) {
        this.trains.put(train.id, train);
        this.movingTrains.add(train);
        this.markTracksDirty();
    }

    public void removeTrain(UUID id) {
        Train removed = this.trains.remove(id);
        if (removed != null) {
            this.waitingTrains.remove(removed);
            this.movingTrains.remove(removed);
            this.markTracksDirty();
        }
    }

    /**
     * Every train walks the graph once a tick, on the overworld's tick, because one save holds
     * every dimension's track.
     */
    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.side != Side.SERVER
            || event.world.provider.getDimension() != 0) {
            return;
        }
        INSTANCE.tick(event.world);
    }

    /**
     * The order matters. Signal groups are emptied first, then every edge point gets a chance to
     * spread its block, then the trains move and claim what they are in, and only then do the
     * signals read back what the trains have done.
     */
    private void tick(World world) {
        for (TrackGraph graph : this.trackNetworks.values()) {
            this.signalEdgeGroups.computeIfAbsent(graph.id,
                id -> new SignalEdgeGroup(id).asFallback());
        }

        for (SignalEdgeGroup group : this.signalEdgeGroups.values()) {
            group.trains.clear();
            group.reserved = null;
            group.crossing.clear();
        }
        this.linkCrossingBlocks();

        for (TrackGraph graph : this.trackNetworks.values()) {
            graph.tickPoints(true);
        }

        this.tickTrains(world);

        for (TrackGraph graph : this.trackNetworks.values()) {
            graph.tickPoints(false);
        }
    }

    private void linkCrossingBlocks() {
        if (this.crossings == null) {
            this.crossings = TrackCrossings.find(this.trackNetworks.values());
        }
        for (TrackCrossings.Crossing crossing : this.crossings) {
            SignalEdgeGroup group = this.signalEdgeGroups.get(crossing.edge().getEdgeData()
                .getGroupAtPosition(crossing.graph(), crossing.position()));
            SignalEdgeGroup other = this.signalEdgeGroups.get(crossing.other().getEdgeData()
                .getGroupAtPosition(crossing.otherGraph(), crossing.otherPosition()));
            if (group != null && other != null && group != other) {
                group.crossing.add(other);
                other.crossing.add(group);
            }
        }
    }

    /** Has crossings looked for again, once track has changed. */
    public void trackChanged() {
        this.crossings = null;
    }

    private void tickTrains(World world) {
        List<Train> order = new ArrayList<>(this.waitingTrains);
        order.addAll(this.movingTrains);
        for (Train train : order) {
            train.earlyTick(world);
        }
        for (Train train : order) {
            train.tick(world);
        }

        for (Train train : order) {
            if (train.invalid) {
                this.removeTrain(train.id);
                continue;
            }
            boolean waiting = train.navigation.waitingForSignal != null;
            List<Train> from = waiting ? this.movingTrains : this.waitingTrains;
            if (from.remove(train)) {
                (waiting ? this.waitingTrains : this.movingTrains).add(train);
            }
        }
    }

    /** The overworld's save file holds every dimension's track, the same way Create does it. */
    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) {
            return;
        }
        INSTANCE.cleanUp();
        INSTANCE.savedData = RailwaySavedData.load(world);
        INSTANCE.trackNetworks = INSTANCE.savedData.getTrackNetworks();
        INSTANCE.signalEdgeGroups = INSTANCE.savedData.getSignalEdgeGroups();
        INSTANCE.trains = INSTANCE.savedData.readTrains(INSTANCE.trackNetworks);
        INSTANCE.movingTrains.addAll(INSTANCE.trains.values());
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (!world.isRemote && world.provider.getDimension() == 0) {
            INSTANCE.cleanUp();
        }
    }

    public void cleanUp() {
        this.crossings = null;
        RailwaySync.forget();
        this.trackNetworks = new HashMap<>();
        this.trains = new HashMap<>();
        this.waitingTrains.clear();
        this.movingTrains.clear();
        this.signalEdgeGroups = new HashMap<>();
        this.savedData = null;
    }

    public void markTracksDirty() {
        if (this.savedData != null) {
            this.savedData.markDirty();
        }
    }

    public TrackGraph getOrCreateGraph(UUID id, int netId) {
        return this.trackNetworks.computeIfAbsent(id, uuid -> {
            TrackGraph graph = new TrackGraph(uuid);
            graph.setNetId(netId);
            return graph;
        });
    }

    public void putGraph(TrackGraph graph) {
        this.trackNetworks.put(graph.id, graph);
        this.markTracksDirty();
    }

    public void removeGraph(TrackGraph graph) {
        this.trackNetworks.remove(graph.id);
        this.signalEdgeGroups.remove(graph.id);
        // A short line loses every node to a rebuild, and its points have to find the new graph.
        for (TrackEdgePoint point : graph.getAllPoints()) {
            World world = DimensionManager.getWorld(point.edgeLocation[0].getDimension());
            if (world != null) {
                point.invalidate(world);
            }
        }
        this.markTracksDirty();
    }

    public void updateSplitGraph(TrackGraph graph) {
        Set<TrackGraph> disconnected = graph.findDisconnectedGraphs();
        for (TrackGraph split : disconnected) {
            this.putGraph(split);
        }
        if (!disconnected.isEmpty()) {
            this.markTracksDirty();
        }
    }

    public @Nullable TrackGraph getGraph(TrackNodeLocation location) {
        for (TrackGraph graph : this.trackNetworks.values()) {
            if (graph.locateNode(location) != null) {
                return graph;
            }
        }
        return null;
    }

    public List<TrackGraph> getGraphs(TrackNodeLocation location) {
        List<TrackGraph> found = null;
        for (TrackGraph graph : this.trackNetworks.values()) {
            if (graph.locateNode(location) == null) {
                continue;
            }
            if (found == null) {
                found = new ArrayList<>();
            }
            found.add(graph);
        }
        return found == null ? Collections.emptyList() : found;
    }

    public Map<UUID, Train> trains() {
        return Collections.unmodifiableMap(this.trains);
    }
}

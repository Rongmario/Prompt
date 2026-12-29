/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import zone.rong.prompt.content.trains.track.TrackMaterial;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.trains.track.BezierConnection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;

/**
 * One connected track network: its nodes, and the edges between them in both directions.
 *
 * <p>Nodes are keyed by location, so the walk that builds the graph can ask whether a place is
 * already known without searching. Edges are kept per node in an identity map, because two nodes at
 * the same place are the same node.
 */
public class TrackGraph {

    private static final AtomicInteger GRAPH_NET_IDS = new AtomicInteger();
    private static final AtomicInteger NODE_NET_IDS = new AtomicInteger();

    public final UUID id;

    private final Map<TrackNodeLocation, TrackNode> nodes = new HashMap<>();
    private final Map<Integer, TrackNode> nodesById = new HashMap<>();
    private final Map<TrackNode, Map<TrackNode, TrackEdge>> connectionsByNode =
        new IdentityHashMap<>();
    private final EdgePointStorage edgePoints = new EdgePointStorage();

    private int netId;

    public TrackGraph() {
        this(UUID.randomUUID());
    }

    public TrackGraph(UUID id) {
        this.id = id;
        this.netId = nextGraphId();
    }

    public static int nextNodeId() {
        return NODE_NET_IDS.incrementAndGet();
    }

    public static int nextGraphId() {
        return GRAPH_NET_IDS.incrementAndGet();
    }

    public int getNetId() {
        return this.netId;
    }

    public void setNetId(int netId) {
        this.netId = netId;
    }

    public Set<TrackNodeLocation> getNodes() {
        return this.nodes.keySet();
    }

    public boolean isEmpty() {
        return this.nodes.isEmpty();
    }

    public @Nullable TrackNode locateNode(World world, Vec3d position) {
        return this.locateNode(new TrackNodeLocation(position).in(world));
    }

    public @Nullable TrackNode locateNode(TrackNodeLocation location) {
        return this.nodes.get(location);
    }

    public @Nullable TrackNode getNode(int netId) {
        return this.nodesById.get(netId);
    }

    public boolean createNodeIfAbsent(DiscoveredLocation location) {
        if (!this.addNodeIfAbsent(new TrackNode(location, nextNodeId(), location.getNormal()))) {
            return false;
        }
        this.markDirty();
        return true;
    }

    public void loadNode(TrackNodeLocation location, int netId, Vec3d normal) {
        this.addNode(new TrackNode(location, netId, normal));
    }

    public void addNode(TrackNode node) {
        TrackNodeLocation location = node.getLocation();
        if (this.nodes.containsKey(location)) {
            this.removeNode(location);
        }
        this.nodes.put(location, node);
        this.nodesById.put(node.getNetId(), node);
    }

    public boolean addNodeIfAbsent(TrackNode node) {
        if (this.nodes.putIfAbsent(node.getLocation(), node) != null) {
            return false;
        }
        this.nodesById.put(node.getNetId(), node);
        return true;
    }

    public boolean removeNode(TrackNodeLocation location) {
        TrackNode removed = this.nodes.remove(location);
        if (removed == null) {
            return false;
        }
        this.nodesById.remove(removed.getNetId());

        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (train.graph == this && train.isTravellingOn(removed)) {
                train.detachFromTracks();
            }
        }

        GlobalRailwayManager.get().trackChanged();
        Map<TrackNode, TrackEdge> connections = this.connectionsByNode.remove(removed);
        if (connections == null) {
            return true;
        }
        for (TrackNode neighbour : connections.keySet()) {
            Map<TrackNode, TrackEdge> back = this.connectionsByNode.get(neighbour);
            if (back != null) {
                back.remove(removed);
            }
        }
        return true;
    }

    public Map<TrackNode, TrackEdge> getConnectionsFrom(@Nullable TrackNode node) {
        if (node == null) {
            return new HashMap<>();
        }
        return this.connectionsByNode.getOrDefault(node, new HashMap<>());
    }

    public @Nullable TrackEdge getConnection(TrackNode from, TrackNode to) {
        return this.getConnectionsFrom(from).get(to);
    }

    public <T extends TrackEdgePoint> void addPoint(EdgePointType<T> type, T point) {
        this.edgePoints.put(type, point);
        EdgePointManager.onEdgePointAdded(this, point);
        this.markDirty();
    }

    public <T extends TrackEdgePoint> @Nullable T getPoint(EdgePointType<T> type,
                                                           @Nullable UUID id) {
        return id == null ? null : this.edgePoints.get(type, id);
    }

    public <T extends TrackEdgePoint> Collection<T> getPoints(EdgePointType<T> type) {
        return this.edgePoints.values(type);
    }

    public <T extends TrackEdgePoint> @Nullable T removePoint(EdgePointType<T> type,
                                                              @Nullable UUID id) {
        T removed = id == null ? null : this.edgePoints.remove(type, id);
        if (removed != null) {
            EdgePointManager.onEdgePointRemoved(this, removed);
            this.markDirty();
        }
        return removed;
    }

    /**
     * Edge points tick twice: once before the trains move, so a signal can spread its block, and
     * once after, so it reports what the trains have just done.
     */
    public void tickPoints(boolean preTrains) {
        this.edgePoints.tick(this, preTrains);
    }

    public List<TrackEdgePoint> getAllPoints() {
        return this.edgePoints.all();
    }

    /**
     * Puts every edge point back onto the edges it belongs to, and drops the ones whose track is
     * gone. The graph is torn down and rebuilt whenever track changes, so the edges a point was
     * sitting on are fresh objects that have never heard of it.
     */
    public void refreshEdgePoints(World world) {
        for (TrackEdgePoint point : this.edgePoints.all()) {
            TrackNode node1 = this.locateNode(point.edgeLocation[0]);
            TrackNode node2 = this.locateNode(point.edgeLocation[1]);
            TrackEdge edge = node1 == null || node2 == null ? null
                : this.getConnection(node1, node2);

            if (edge == null) {
                this.edgePoints.remove(point.getType(), point.getId());
                point.invalidate(world);
                continue;
            }

            EdgePointManager.onEdgePointAdded(this, point);
            if (point instanceof SignalBoundary boundary) {
                boundary.queueUpdateAll();
            }
        }
    }

    public void connectNodes(DiscoveredLocation location1, DiscoveredLocation location2) {
        TrackNode node1 = this.nodes.get(location1);
        TrackNode node2 = this.nodes.get(location2);
        if (node1 == null || node2 == null) {
            return;
        }
        BezierConnection turn = location2.getTurn();
        TrackMaterial material = location2.getMaterial();
        this.putConnection(node1, node2, new TrackEdge(node1, node2, turn, material));
        this.putConnection(node2, node1,
            new TrackEdge(node2, node1, turn == null ? null : turn.secondary(), material));
        this.markDirty();
    }

    public void disconnectNodes(TrackNode node1, TrackNode node2) {
        GlobalRailwayManager.get().trackChanged();
        Map<TrackNode, TrackEdge> from1 = this.connectionsByNode.get(node1);
        Map<TrackNode, TrackEdge> from2 = this.connectionsByNode.get(node2);
        if (from1 != null) {
            from1.remove(node2);
        }
        if (from2 != null) {
            from2.remove(node1);
        }
    }

    public boolean putConnection(TrackNode node1, TrackNode node2, TrackEdge edge) {
        GlobalRailwayManager.get().trackChanged();
        Map<TrackNode, TrackEdge> connections =
            this.connectionsByNode.computeIfAbsent(node1, node -> new IdentityHashMap<>());
        return connections.put(node2, edge) == null;
    }

    /** Hands every node, edge and edge point to {@code other}, which is how two graphs become one. */
    public void transferAll(TrackGraph other) {
        this.edgePoints.transferAll(other.edgePoints);
        this.nodes.forEach((location, node) -> other.addNodeIfAbsent(node));
        this.connectionsByNode.forEach((node1, map) -> map.forEach((node2, edge) -> {
            TrackNode first = other.locateNode(node1.getLocation());
            TrackNode second = other.locateNode(node2.getLocation());
            if (first != null && second != null) {
                other.putConnection(first, second, edge);
            }
        }));
        this.nodes.clear();
        this.nodesById.clear();
        this.connectionsByNode.clear();

        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (train.graph == this) {
                train.graph = other;
            }
        }
    }

    /**
     * Splits this graph wherever it is no longer connected, leaving the first piece here and
     * returning the rest as graphs of their own.
     */
    public Set<TrackGraph> findDisconnectedGraphs() {
        Set<TrackGraph> discovered = new HashSet<>();
        Set<TrackNodeLocation> remaining = new HashSet<>(this.nodes.keySet());
        List<TrackNodeLocation> frontier = new ArrayList<>();
        TrackGraph target = null;

        while (!remaining.isEmpty()) {
            if (target != null) {
                discovered.add(target);
            }

            TrackNodeLocation start = remaining.iterator().next();
            remaining.remove(start);
            frontier.add(start);

            while (!frontier.isEmpty()) {
                TrackNodeLocation current = frontier.remove(0);
                TrackNode currentNode = this.locateNode(current);
                for (TrackNode connected : this.getConnectionsFrom(currentNode).keySet()) {
                    if (remaining.remove(connected.getLocation())) {
                        frontier.add(connected.getLocation());
                    }
                }
                if (target != null && currentNode != null) {
                    this.transfer(currentNode, target);
                }
            }

            target = new TrackGraph();
        }

        return discovered;
    }

    private void transfer(TrackNode node, TrackGraph target) {
        target.addNode(node);

        Map<TrackNode, TrackEdge> connections = this.getConnectionsFrom(node);
        if (!connections.isEmpty()) {
            target.connectionsByNode.put(node, connections);
            for (TrackEdge edge : connections.values()) {
                for (TrackEdgePoint point : edge.getEdgeData().getPoints()) {
                    target.edgePoints.put(point.getType(), point);
                    this.edgePoints.remove(point.getType(), point.getId());
                }
            }
        }

        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (train.graph == this && train.isTravellingOn(node)) {
                train.graph = target;
            }
        }

        this.nodes.remove(node.getLocation());
        this.nodesById.remove(node.getNetId());
        this.connectionsByNode.remove(node);
    }

    public double distanceToLocationSqr(World world, Vec3d location) {
        double nearest = Double.MAX_VALUE;
        int dimension = world.provider.getDimension();
        for (TrackNodeLocation node : this.nodes.keySet()) {
            if (node.getDimension() != dimension) {
                continue;
            }
            nearest = Math.min(nearest, node.getLocation().squareDistanceTo(location));
        }
        return nearest;
    }

    public void markDirty() {
        GlobalRailwayManager.get().markTracksDirty();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("Id", this.id);

        Map<TrackNode, Integer> indices = new IdentityHashMap<>();
        NBTTagList nodeList = new NBTTagList();

        int index = 0;
        for (TrackNode node : this.nodes.values()) {
            indices.put(node, index);
            NBTTagCompound nodeTag = new NBTTagCompound();
            nodeTag.setTag("Location", node.getLocation().write());
            nodeTag.setTag("Normal", writeVec(node.getNormal()));
            nodeList.appendTag(nodeTag);
            index++;
        }

        this.connectionsByNode.forEach((node1, map) -> {
            Integer index1 = indices.get(node1);
            if (index1 == null) {
                return;
            }
            NBTTagList connectionList = new NBTTagList();
            map.forEach((node2, edge) -> {
                Integer index2 = indices.get(node2);
                if (index2 != null) {
                    connectionList.appendTag(new NBTTagInt(index2));
                }
            });
            nodeList.getCompoundTagAt(index1).setTag("Connections", connectionList);
        });

        tag.setTag("Nodes", nodeList);
        tag.setTag("Points", this.edgePoints.write());

        NBTTagList edgeList = new NBTTagList();
        this.connectionsByNode.forEach((node1, map) -> map.forEach((node2, edge) -> {
            EdgeData data = edge.getEdgeData();
            if (edge.getTurn() == null && edge.getMaterial() == TrackMaterial.ANDESITE && !data.hasPoints()
                && EdgeData.PASSIVE_GROUP.equals(data.getSingleSignalGroup())) {
                return;
            }
            Integer index1 = indices.get(node1);
            Integer index2 = indices.get(node2);
            if (index1 == null || index2 == null) {
                return;
            }
            NBTTagCompound edgeTag = data.write();
            if (edge.getTurn() != null) {
                edgeTag.setTag("Turn", edge.getTurn().write(BlockPos.ORIGIN));
            }
            edgeTag.setString("Material", edge.getMaterial().id().toString());
            edgeTag.setInteger("Node1", index1);
            edgeTag.setInteger("Node2", index2);
            edgeList.appendTag(edgeTag);
        }));
        tag.setTag("Edges", edgeList);
        return tag;
    }

    public static TrackGraph read(NBTTagCompound tag) {
        TrackGraph graph = new TrackGraph(tag.getUniqueId("Id"));
        NBTTagList nodeList = tag.getTagList("Nodes", 10);

        Map<Integer, TrackNode> indices = new HashMap<>();
        for (int i = 0; i < nodeList.tagCount(); i++) {
            NBTTagCompound nodeTag = nodeList.getCompoundTagAt(i);
            TrackNodeLocation location = TrackNodeLocation.read(nodeTag.getCompoundTag("Location"));
            graph.loadNode(location, nextNodeId(), readVec(nodeTag.getTagList("Normal", 6)));
            indices.put(i, graph.locateNode(location));
        }

        for (int i = 0; i < nodeList.tagCount(); i++) {
            NBTTagCompound nodeTag = nodeList.getCompoundTagAt(i);
            TrackNode node1 = indices.get(i);
            if (node1 == null) {
                continue;
            }
            NBTTagList connectionList = nodeTag.getTagList("Connections", 3);
            for (int c = 0; c < connectionList.tagCount(); c++) {
                TrackNode node2 = indices.get(connectionList.getIntAt(c));
                if (node2 != null) {
                    graph.putConnection(node1, node2, new TrackEdge(node1, node2));
                }
            }
        }

        graph.edgePoints.read(tag.getCompoundTag("Points"));

        NBTTagList edgeList = tag.getTagList("Edges", 10);
        for (int i = 0; i < edgeList.tagCount(); i++) {
            NBTTagCompound edgeTag = edgeList.getCompoundTagAt(i);
            TrackNode node1 = indices.get(edgeTag.getInteger("Node1"));
            TrackNode node2 = indices.get(edgeTag.getInteger("Node2"));
            if (node1 == null || node2 == null) {
                continue;
            }
            TrackEdge edge = graph.getConnection(node1, node2);
            TrackMaterial material = TrackMaterial.get(edgeTag.getString("Material"));
            if (edge != null && (edgeTag.hasKey("Turn") || material != TrackMaterial.ANDESITE)) {
                edge = new TrackEdge(node1, node2, edgeTag.hasKey("Turn")
                    ? BezierConnection.read(edgeTag.getCompoundTag("Turn"), BlockPos.ORIGIN) : null,
                    material);
                graph.putConnection(node1, node2, edge);
            }
            if (edge != null) {
                edge.setEdgeData(EdgeData.read(edgeTag, edge, graph));
            }
        }

        return graph;
    }

    private static NBTTagList writeVec(Vec3d vec) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagDouble(vec.x));
        list.appendTag(new NBTTagDouble(vec.y));
        list.appendTag(new NBTTagDouble(vec.z));
        return list;
    }

    private static Vec3d readVec(NBTTagList list) {
        if (list.tagCount() < 3) {
            return new Vec3d(0, 1, 0);
        }
        return new Vec3d(list.getDoubleAt(0), list.getDoubleAt(1), list.getDoubleAt(2));
    }
}

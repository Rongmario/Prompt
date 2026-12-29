/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/**
 * Rebuilds the graph around a track block that was just placed or broken.
 *
 * <p>Adding track tears down every node it can immediately reach, merges the graphs those nodes
 * belonged to, then walks the run again and puts nodes back only where the track actually bends,
 * crosses or ends. That is what keeps a long straight run to two nodes rather than one per block.
 */
public final class TrackPropagator {

    /** A long straight run still terminates, because a broken graph must not hang the server. */
    private static final int WALK_LIMIT = 1000;

    private TrackPropagator() {}

    public static void onRailRemoved(World world, BlockPos pos, IBlockState state) {
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return;
        }

        Collection<DiscoveredLocation> ends =
            track.getConnected(world, pos, state, world.provider.getDimension());

        rebuild(world, ends, pos);
    }

    /** A curve is gone while both of its blocks stay. */
    public static void onCurveRemoved(World world, BezierConnection curve) {
        int dimension = world.provider.getDimension();
        rebuild(world, Arrays.asList(
            new DiscoveredLocation(dimension, curve.starts.first())
                .raised(curve.yOffsetAt(curve.starts.first())),
            new DiscoveredLocation(dimension, curve.starts.second())
                .raised(curve.yOffsetAt(curve.starts.second()))), null);
    }

    /** A block's ends have moved: takes down the nodes they had and walks the run again. */
    public static void onRailChanged(World world, Collection<DiscoveredLocation> former) {
        rebuild(world, former, null);
    }

    private static void rebuild(World world, Collection<DiscoveredLocation> ends,
                                @Nullable BlockPos removedPos) {
        GlobalRailwayManager manager = GlobalRailwayManager.get();
        for (DiscoveredLocation removed : ends) {
            for (TrackGraph graph : manager.getGraphs(removed)) {
                graph.removeNode(removed);
                if (graph.isEmpty()) {
                    manager.removeGraph(graph);
                }
            }
        }

        Set<BlockPos> toVisit = new HashSet<>();
        for (DiscoveredLocation removed : ends) {
            toVisit.addAll(removed.allAdjacent());
        }

        Set<TrackGraph> affected = new HashSet<>();
        for (BlockPos neighbour : toVisit) {
            if (neighbour.equals(removedPos)) {
                continue;
            }
            TrackGraph graph = onRailAdded(world, neighbour, world.getBlockState(neighbour));
            if (graph != null) {
                affected.add(graph);
            }
        }

        for (TrackGraph graph : affected) {
            manager.updateSplitGraph(graph);
        }
        for (TrackGraph graph : manager.getTrackNetworks()) {
            graph.refreshEdgePoints(world);
        }
        manager.markTracksDirty();
    }

    public static @Nullable TrackGraph onRailAdded(World world, BlockPos pos, IBlockState state) {
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return null;
        }

        GlobalRailwayManager manager = GlobalRailwayManager.get();
        int dimension = world.provider.getDimension();

        // 1. Pull down every node this run already had, remembering which graphs they were in.

        List<Entry> frontier = new ArrayList<>();
        Set<DiscoveredLocation> visited = new HashSet<>();
        Set<TrackGraph> connectedGraphs = new HashSet<>();
        addInitialEnds(world, pos, state, track, dimension, frontier);

        for (int safety = WALK_LIMIT; !frontier.isEmpty(); safety--) {
            if (safety <= 0) {
                break;
            }
            Entry entry = frontier.remove(0);
            List<TrackGraph> graphs = manager.getGraphs(entry.current);
            for (TrackGraph graph : graphs) {
                graph.removeNode(entry.current);
                connectedGraphs.add(graph);
            }
            if (!graphs.isEmpty()) {
                continue;
            }
            Collection<DiscoveredLocation> ends =
                ITrackBlock.walkConnectedTracks(world, entry.current);
            ends.remove(entry.previous);
            continueSearch(frontier, visited, entry, ends);
        }

        frontier.clear();
        visited.clear();

        // 2. One graph for the whole run: the ones that met here become one.

        for (Iterator<TrackGraph> iterator = connectedGraphs.iterator(); iterator.hasNext();) {
            TrackGraph graph = iterator.next();
            if (!graph.isEmpty() || connectedGraphs.size() == 1) {
                continue;
            }
            manager.removeGraph(graph);
            iterator.remove();
        }

        TrackGraph graph = null;
        if (connectedGraphs.size() > 1) {
            for (TrackGraph other : connectedGraphs) {
                if (graph == null) {
                    graph = other;
                    continue;
                }
                other.transferAll(graph);
                manager.removeGraph(other);
            }
        } else if (connectedGraphs.size() == 1) {
            graph = connectedGraphs.iterator().next();
        } else {
            graph = new TrackGraph();
            manager.putGraph(graph);
        }

        // 3. Find somewhere along the run that deserves a node, and start from there.

        addInitialEnds(world, pos, state, track, dimension, frontier);
        DiscoveredLocation startNode = null;

        for (int safety = WALK_LIMIT; !frontier.isEmpty(); safety--) {
            if (safety <= 0) {
                break;
            }
            Entry entry = frontier.remove(0);
            Collection<DiscoveredLocation> ends =
                ITrackBlock.walkConnectedTracks(world, entry.current);
            boolean first = entry.previous == null;
            if (!first) {
                ends.remove(entry.previous);
            }
            if (isValidGraphNodeLocation(entry.current, ends, first)) {
                startNode = entry.current;
                break;
            }
            continueSearch(frontier, visited, entry, ends);
        }

        frontier.clear();
        if (startNode == null) {
            graph.refreshEdgePoints(world);
            return graph;
        }

        // 4. Walk the whole run from there, connecting each node to the last one found.

        graph.createNodeIfAbsent(startNode);
        frontier.add(new Entry(startNode, null, startNode));

        for (int safety = WALK_LIMIT; !frontier.isEmpty(); safety--) {
            if (safety <= 0) {
                break;
            }
            Entry entry = frontier.remove(0);
            DiscoveredLocation parent = entry.parent;
            Collection<DiscoveredLocation> ends =
                ITrackBlock.walkConnectedTracks(world, entry.current);
            boolean first = entry.previous == null;
            if (!first) {
                ends.remove(entry.previous);
            }

            if (entry.current != startNode
                && isValidGraphNodeLocation(entry.current, ends, first)) {
                boolean isNew = graph.createNodeIfAbsent(entry.current);
                if (parent != null) {
                    graph.connectNodes(parent, entry.current);
                }
                parent = entry.current;
                if (!isNew) {
                    continue;
                }
            }

            for (DiscoveredLocation end : ends) {
                frontier.add(new Entry(parent, entry.current, end));
            }
        }

        graph.refreshEdgePoints(world);
        manager.markTracksDirty();
        return graph;
    }

    private static void addInitialEnds(World world, BlockPos pos, IBlockState state,
                                       ITrackBlock track, int dimension, List<Entry> frontier) {
        for (DiscoveredLocation initial : track.getConnected(world, pos, state, dimension)) {
            frontier.add(new Entry(null, null, initial));
        }
    }

    private static void continueSearch(List<Entry> frontier, Set<DiscoveredLocation> visited,
                                       Entry entry, Collection<DiscoveredLocation> ends) {
        for (DiscoveredLocation end : ends) {
            if (visited.add(end)) {
                frontier.add(new Entry(null, entry.current, end));
            }
        }
    }

    /**
     * Whether a node belongs here. Track that simply runs through gets none, unless it bends, the
     * run branches, or the place is on the sixteen-block grid Create anchors long runs to.
     */
    public static boolean isValidGraphNodeLocation(DiscoveredLocation location,
                                                   Collection<DiscoveredLocation> next,
                                                   boolean first) {
        if (next.size() - (first ? 1 : 0) != 1) {
            return true;
        }
        if (location.shouldForceNode()) {
            return true;
        }
        for (DiscoveredLocation end : next) {
            // An edge is of one material, so a change of it ends the edge.
            if (end.shouldForceNode() || end.getMaterial() != location.getMaterial()) {
                return true;
            }
        }

        Vec3d direction = location.getDirection();
        if (direction != null) {
            for (DiscoveredLocation end : next) {
                if (end.notInLineWith(direction)) {
                    return true;
                }
            }
        }

        Vec3d vec = location.getLocation();
        boolean centeredX = Math.abs(vec.x - Math.round(vec.x)) > 1.0E-4D;
        boolean centeredZ = Math.abs(vec.z - Math.round(vec.z)) > 1.0E-4D;
        if (centeredX && !centeredZ) {
            return Math.round(vec.z) % 16 == 0;
        }
        return Math.round(vec.x) % 16 == 0;
    }

    private static final class Entry {

        private final @Nullable DiscoveredLocation parent;
        private final @Nullable DiscoveredLocation previous;
        private final DiscoveredLocation current;

        private Entry(@Nullable DiscoveredLocation parent, @Nullable DiscoveredLocation previous,
                      DiscoveredLocation current) {
            this.parent = parent;
            this.previous = previous;
            this.current = current;
        }
    }
}

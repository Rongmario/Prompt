/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import java.util.Collection;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import zone.rong.prompt.content.trains.track.ITrackBlock;

/**
 * Finds where a block of track sits on the graph, which is how anything standing on the track names
 * the stretch it belongs to.
 */
public final class TrackGraphHelper {

    private static final double TOLERANCE = 1 / 4096.0D;

    /** How far the walk looks for the nodes either side of a block, in blocks and in steps. */
    private static final int MAX_STEPS = 100;
    private static final double MAX_DISTANCE = 32;

    private TrackGraphHelper() {}

    /**
     * The edge the given block lies on, looking along {@code targetAxis} in {@code direction}, with
     * how far along that edge the block's centre is. Null when the track is not on a graph yet.
     */
    public static @Nullable TrackGraphLocation getCurveGraphLocationAt(
        World world, BlockPos pos, AxisDirection direction, BezierTrackPointLocation point) {
        if (!(world.getTileEntity(pos) instanceof TrackBlockEntity track)) {
            return null;
        }
        BezierConnection curve = track.getConnections().get(point.curveTarget());
        if (curve == null || !curve.primary) {
            return null;
        }
        TrackNodeLocation start = new TrackNodeLocation(curve.starts.first()).in(world)
            .raised(curve.yOffsetAt(curve.starts.first()));
        TrackNodeLocation end = new TrackNodeLocation(curve.starts.second()).in(world)
            .raised(curve.yOffsetAt(curve.starts.second()));
        TrackGraph graph = GlobalRailwayManager.get().getGraph(start);
        if (graph == null) {
            return null;
        }
        TrackNode from = graph.locateNode(start);
        TrackNode to = graph.locateNode(end);
        if (from == null || to == null) {
            return null;
        }
        TrackEdge edge = graph.getConnection(from, to);
        if (edge == null || edge.getTurn() == null) {
            return null;
        }

        int segment = Math.max(1, Math.min(point.segment(), curve.getSegmentCount() - 1));
        double along = curve.getSegmentT(segment) * edge.getLength();
        boolean positive = direction == AxisDirection.POSITIVE;

        TrackGraphLocation location = new TrackGraphLocation();
        location.graph = graph;
        location.node1 = positive ? end : start;
        location.node2 = positive ? start : end;
        location.position = positive ? edge.getLength() - along : along;
        return location;
    }

    public static @Nullable TrackGraphLocation getGraphLocationAt(World world, BlockPos pos,
                                                                  AxisDirection direction,
                                                                  Vec3d targetAxis) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return null;
        }

        GlobalRailwayManager manager = GlobalRailwayManager.get();
        Vec3d axis = targetAxis.scale(direction.getOffset());
        double length = axis.length();
        Vec3d start = new Vec3d(pos.getX() + 0.5D,
            pos.getY() + track.getElevationAtCenter(world, pos, state), pos.getZ() + 0.5D);

        // The block's own centre may already be a node, in which case the edge starts here.
        TrackNodeLocation center = new TrackNodeLocation(start).in(world);
        TrackGraph graph = manager.getGraph(center);
        if (graph != null) {
            TrackNode node = graph.locateNode(center);
            if (node != null) {
                for (Map.Entry<TrackNode, TrackEdge> entry :
                    graph.getConnectionsFrom(node).entrySet()) {
                    if (entry.getValue().getTurn() != null) {
                        continue;
                    }
                    Vec3d edgeDirection = entry.getValue().getDirection(true);
                    if (edgeDirection.scale(length).squareDistanceTo(axis.scale(-1)) > TOLERANCE) {
                        continue;
                    }
                    TrackGraphLocation location = new TrackGraphLocation();
                    location.graph = graph;
                    location.node1 = node.getLocation();
                    location.node2 = entry.getKey().getLocation();
                    location.position = 0;
                    return location;
                }
            }
        }

        // Otherwise the block sits between two nodes, so the run is walked both ways to find them.
        TrackNode frontNode = null;
        TrackNode backNode = null;
        double position = 0;
        boolean singleTrackPiece = true;

        for (DiscoveredLocation end : track.getConnected(world, pos, state,
            world.provider.getDimension())) {
            Vec3d offset = end.getLocation().subtract(start).normalize().scale(length);
            Vec3d flat = new Vec3d(offset.x, 0, offset.z).normalize();
            boolean forward = flat.squareDistanceTo(
                new Vec3d(-axis.x, 0, -axis.z).normalize()) < TOLERANCE;
            boolean backwards = flat.squareDistanceTo(
                new Vec3d(axis.x, 0, axis.z).normalize()) < TOLERANCE;
            if (!forward && !backwards) {
                continue;
            }

            DiscoveredLocation current = end;
            DiscoveredLocation previous = null;
            double distance = 0;

            for (int i = 0; i < MAX_STEPS && distance < MAX_DISTANCE; i++) {
                if (graph == null) {
                    graph = manager.getGraph(current);
                }

                if (graph == null || graph.locateNode(current) == null) {
                    singleTrackPiece = false;
                    DiscoveredLocation next =
                        step(world, current, previous, forward ? axis.scale(-1) : axis, length);
                    if (next == null) {
                        break;
                    }
                    distance += next.getLocation().distanceTo(current.getLocation());
                    previous = current;
                    current = next;
                    continue;
                }

                TrackNode node = graph.locateNode(current);
                if (forward) {
                    frontNode = node;
                }
                if (backwards) {
                    backNode = node;
                    position = distance + length / 2;
                }
                break;
            }
        }

        if (frontNode == null || backNode == null) {
            return null;
        }

        if (singleTrackPiece) {
            position = frontNode.getLocation().getLocation()
                .distanceTo(backNode.getLocation().getLocation()) / 2.0D;
        }

        TrackGraphLocation location = new TrackGraphLocation();
        location.graph = graph;
        location.node1 = backNode.getLocation();
        location.node2 = frontNode.getLocation();
        location.position = position;
        return location;
    }

    /** The next track end along {@code heading}, skipping the one the walk just came from. */
    private static @Nullable DiscoveredLocation step(World world, DiscoveredLocation current,
                                                     @Nullable DiscoveredLocation previous,
                                                     Vec3d heading, double length) {
        Collection<DiscoveredLocation> reachable = ITrackBlock.walkConnectedTracks(world, current);
        for (DiscoveredLocation candidate : reachable) {
            if (candidate.equals(previous) || candidate.equals(current)
                || candidate.getTurn() != null) {
                continue;
            }
            Vec3d diff = candidate.getLocation().subtract(current.getLocation());
            if (heading.squareDistanceTo(diff.normalize().scale(length)) > TOLERANCE) {
                continue;
            }
            return candidate;
        }
        return null;
    }
}

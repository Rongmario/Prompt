/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/** What the graph walk needs from a block carrying track. */
public interface ITrackBlock {

    Vec3d getUpNormal(IBlockAccess world, BlockPos pos, IBlockState state);

    List<Vec3d> getTrackAxes(IBlockAccess world, BlockPos pos, IBlockState state);

    boolean trackEquals(IBlockState first, IBlockState second);

    /** The bogey a station places on this piece of track, already turned to run along it. */
    IBlockState getBogeyAnchor(IBlockAccess world, BlockPos pos, IBlockState state);

    /** False for track a station or a signal must not bind to, which is anything that forks. */
    default boolean supportsEdgePoints() {
        return true;
    }

    /** Half a block up on a slope, because that is where its track crosses the block's centre. */
    default TrackMaterial getTrackMaterial(IBlockAccess world, BlockPos pos) {
        return TrackMaterial.ANDESITE;
    }

    default double getElevationAtCenter(IBlockAccess world, BlockPos pos, IBlockState state) {
        return state.getValue(TrackBlock.SHAPE).isAscending() ? 0.5D : 0;
    }

    /**
     * Both ends of the track on this block, as node locations. A crossing reports the ends of each
     * of its axes, which is what makes it a junction in the graph.
     */
    /** How many pixels above the block the track's end at {@code end} stands. */
    default int getYOffsetAt(IBlockAccess world, BlockPos pos, Vec3d end) {
        return 0;
    }

    default Collection<DiscoveredLocation> getConnected(IBlockAccess world, BlockPos pos,
                                                        IBlockState state, int dimension) {
        return this.getConnected(world, pos, state, dimension, null);
    }

    /**
     * The same, but walked from one end. An axis then reports only its other end, and an axis that
     * does not touch {@code fromEnd} reports nothing, which is what keeps a straight run down to
     * one edge between its two ends.
     */
    default Collection<DiscoveredLocation> getConnected(IBlockAccess world, BlockPos pos,
                                                        IBlockState state, int dimension,
                                                        @Nullable TrackNodeLocation fromEnd) {
        Vec3d center = new Vec3d(pos.getX() + 0.5D,
            pos.getY() + this.getElevationAtCenter(world, pos, state), pos.getZ() + 0.5D);
        List<Vec3d> axes = this.getTrackAxes(world, pos, state);
        Vec3d normal = this.getUpNormal(world, pos, state);

        List<DiscoveredLocation> list = new ArrayList<>();
        for (Vec3d axis : axes) {
            DiscoveredLocation[] ends = new DiscoveredLocation[2];
            int index = 0;
            for (double scale : new double[] { 0.5D, -0.5D }) {
                Vec3d end = axis.scale(scale).add(center);
                DiscoveredLocation location = new DiscoveredLocation(dimension, end)
                    .withNormal(normal)
                    .withDirection(axis)
                    .withMaterial(this.getTrackMaterial(world, pos))
                    .raised(this.getYOffsetAt(world, pos, end));
                // A crossing has no single direction through it, so it always gets a node.
                if (axes.size() > 1) {
                    location.forceNode();
                }
                ends[index++] = location;
            }

            if (fromEnd == null) {
                list.add(ends[0]);
                list.add(ends[1]);
                continue;
            }
            boolean first = ends[0].equals(fromEnd);
            boolean second = ends[1].equals(fromEnd);
            if (!first && !second) {
                continue;
            }
            list.add(first ? ends[1] : ends[0]);
        }
        return list;
    }

    /** Every track end that meets {@code location}, looked up through the blocks around it. */
    static Collection<DiscoveredLocation> walkConnectedTracks(IBlockAccess world,
                                                              TrackNodeLocation location) {
        List<DiscoveredLocation> list = new ArrayList<>();
        // A walk crosses a portal, so the node may be in another dimension than it started in.
        if (world instanceof World live && !live.isRemote
            && live.provider.getDimension() != location.getDimension()) {
            world = live.getMinecraftServer().getWorld(location.getDimension());
        }
        for (BlockPos pos : location.allAdjacent()) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof ITrackBlock track) {
                list.addAll(track.getConnected(world, pos, state, location.getDimension(),
                    location));
            }
        }
        return list;
    }
}

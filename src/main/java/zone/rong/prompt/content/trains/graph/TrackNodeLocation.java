/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import zone.rong.prompt.content.trains.track.TrackMaterial;
import zone.rong.prompt.content.trains.track.BezierConnection;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

/**
 * Where a graph node sits, in half-blocks.
 *
 * <p>A node lands either on a block's centre or on the boundary between two blocks, so doubling the
 * coordinates makes both cases whole numbers and the location safe to use as a map key.
 *
 * <p>Create identifies the world with a {@code ResourceKey}; 1.12.2 has a dimension id, which is
 * already one int, so there is no palette to encode it through.
 */
public class TrackNodeLocation extends Vec3i {

    private int dimension;
    /** How far above its block a node on leaning track stands. */
    private int yOffsetPixels;

    public TrackNodeLocation(Vec3d vec) {
        this(vec.x, vec.y, vec.z);
    }

    public TrackNodeLocation(double x, double y, double z) {
        super(MathHelper.floor(Math.round(x * 2)), MathHelper.floor(y) * 2,
            MathHelper.floor(Math.round(z * 2)));
    }

    private TrackNodeLocation(Vec3i packed) {
        super(packed.getX(), packed.getY(), packed.getZ());
    }

    public TrackNodeLocation in(World world) {
        return this.in(world.provider.getDimension());
    }

    public TrackNodeLocation in(int dimension) {
        this.dimension = dimension;
        return this;
    }

    public Vec3d getLocation() {
        return new Vec3d(this.getX() / 2.0D, this.getY() / 2.0D + this.yOffsetPixels / 16.0D,
            this.getZ() / 2.0D);
    }

    public TrackNodeLocation raised(int pixels) {
        this.yOffsetPixels = pixels;
        return this;
    }

    public int getDimension() {
        return this.dimension;
    }

    @Override
    public boolean equals(Object other) {
        return super.equals(other) && other instanceof TrackNodeLocation location
            && location.dimension == this.dimension
            && location.yOffsetPixels == this.yOffsetPixels;
    }

    @Override
    public int hashCode() {
        return (this.getY() + ((this.getZ() + this.yOffsetPixels * 31) * 31 + this.dimension) * 31) * 31
            + this.getX();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Pos", new BlockPos(this.getX(), this.getY(), this.getZ()).toLong());
        tag.setInteger("D", this.dimension);
        if (this.yOffsetPixels != 0) {
            tag.setInteger("YO", this.yOffsetPixels);
        }
        return tag;
    }

    public static TrackNodeLocation read(NBTTagCompound tag) {
        return new TrackNodeLocation(BlockPos.fromLong(tag.getLong("Pos")))
            .in(tag.getInteger("D"))
            .raised(tag.getInteger("YO"));
    }

    /** Every block that could hold a track reaching this node. */
    public Collection<BlockPos> allAdjacent() {
        Set<BlockPos> positions = new HashSet<>();
        Vec3d vec = this.getLocation().subtract(0, this.yOffsetPixels / 16.0D, 0);
        double step = 1 / 8.0D;
        for (int x : SIGNS) {
            for (int y : SIGNS) {
                for (int z : SIGNS) {
                    positions.add(new BlockPos(vec.add(x * step, y * step, z * step)));
                }
            }
        }
        return positions;
    }

    private static final int[] SIGNS = { 1, -1 };

    /**
     * A node location found while walking track, with what the walk learned about it. The walk uses
     * those extras to decide whether the location deserves a node of its own.
     */
    public static class DiscoveredLocation extends TrackNodeLocation {

        private boolean forceNode;
        private @Nullable BezierConnection turn;
        private @Nullable Vec3d direction;
        private Vec3d normal = new Vec3d(0, 1, 0);
        private TrackMaterial material = TrackMaterial.ANDESITE;

        public DiscoveredLocation(int dimension, Vec3d vec) {
            super(vec);
            this.in(dimension);
        }

        @Override
        public DiscoveredLocation raised(int pixels) {
            super.raised(pixels);
            return this;
        }

        public DiscoveredLocation forceNode() {
            this.forceNode = true;
            return this;
        }

        public DiscoveredLocation withNormal(Vec3d normal) {
            this.normal = normal;
            return this;
        }

        public DiscoveredLocation withDirection(@Nullable Vec3d direction) {
            this.direction = direction == null ? null : direction.normalize();
            return this;
        }

        public DiscoveredLocation withMaterial(TrackMaterial material) {
            this.material = material;
            return this;
        }

        public TrackMaterial getMaterial() {
            return this.material;
        }

        /** A curve always ends on a node. */
        public DiscoveredLocation viaTurn(BezierConnection turn) {
            this.turn = turn;
            this.material = turn.material;
            this.forceNode = true;
            return this;
        }

        public @Nullable BezierConnection getTurn() {
            return this.turn;
        }

        public boolean shouldForceNode() {
            return this.forceNode;
        }

        public Vec3d getNormal() {
            return this.normal;
        }

        public @Nullable Vec3d getDirection() {
            return this.direction;
        }

        /** Whether track arriving along {@code direction} bends too far here to run straight on. */
        public boolean notInLineWith(Vec3d direction) {
            if (this.direction == null) {
                return false;
            }
            return Math.max(direction.dotProduct(this.direction),
                direction.dotProduct(this.direction.scale(-1))) < 7 / 8.0D;
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.ClientConfig.TrainMapTheme;

/** Paints every track of a dimension into the tiles. */
@SideOnly(Side.CLIENT)
final class TrainMapTracks {

    private static final int OUTLINE = 0xFF000000;
    private static final int PORTAL_FRAME = 0xFF5B2D4C;
    private static final int PORTAL = 0xFFD67FFF;

    // Straights go before curves so that curves smooth over where the two meet.
    private static final int BACKGROUND = 0;
    private static final int STRAIGHTS = 1;
    private static final int CURVES = 2;

    private final TrainMapTiles tiles;
    private final int dimension;
    private final int main;
    private final int darker;
    private final int shadow;

    /** Where tracks of different heights crossed. */
    private final List<int[]> crossings = new ArrayList<>();

    private TrainMapTracks(TrainMapTiles tiles, int dimension, TrainMapTheme theme) {
        this.tiles = tiles;
        this.dimension = dimension;
        this.main = switch (theme) {
            case RED -> 0xFFD4577C;
            case GREY -> 0xFFB5B5A8;
            case WHITE -> 0xFFF9F9E8;
        };
        this.darker = switch (theme) {
            case RED -> 0xFF7D4370;
            case GREY -> 0xFF6C6E77;
            case WHITE -> 0xFF959588;
        };
        this.shadow = theme == TrainMapTheme.RED ? 0xFF54274A : 0xFF4E5056;
    }

    static void paint(TrainMapTiles tiles, Collection<TrackGraph> graphs, int dimension, TrainMapTheme theme) {
        tiles.clear();
        TrainMapTracks tracks = new TrainMapTracks(tiles, dimension, theme);
        for (int phase = BACKGROUND; phase <= CURVES; phase++) {
            for (TrackGraph graph : graphs) {
                tracks.phase(graph, phase);
            }
        }
        tracks.shadeCrossings();
        tiles.upload();
    }

    private void phase(TrackGraph graph, int phase) {
        for (TrackNodeLocation location : graph.getNodes()) {
            if (location.getDimension() != this.dimension) {
                continue;
            }
            TrackNode node = graph.locateNode(location);
            graph.getConnectionsFrom(node).forEach((other, edge) -> {
                if (edge.isInterDimensional()) {
                    this.portal(location.getLocation(), phase);
                } else if (other.hashCode() <= node.hashCode()) {
                    if (edge.getTurn() == null) {
                        this.straight(location.getLocation(), other.getLocation().getLocation(), phase);
                    } else {
                        this.curve(edge.getTurn(), phase);
                    }
                }
            });
        }
    }

    private void portal(Vec3d at, int phase) {
        int x = MathHelper.floor(at.x);
        int z = MathHelper.floor(at.z);
        if (phase == BACKGROUND) {
            this.tiles.fill(x - 3, z - 2, x + 3, z + 2, OUTLINE);
            this.tiles.fill(x - 2, z - 3, x + 2, z + 3, OUTLINE);
        } else if (phase == STRAIGHTS) {
            for (int i = x - 2; i <= x + 2; i++) {
                for (int j = z - 2; j <= z + 2; j++) {
                    boolean corner = (i - x) * (i - x) + (j - z) * (j - z) > 2;
                    this.paint(i, j, at.y, corner ? PORTAL_FRAME : PORTAL);
                }
            }
        }
    }

    private void straight(Vec3d from, Vec3d to, int phase) {
        if (phase == CURVES) {
            return;
        }
        int stepX = (int) Math.signum(to.x - from.x);
        int stepZ = (int) Math.signum(to.z - from.z);
        double x1 = from.x + stepX * 0.125;
        double z1 = from.z + stepZ * 0.125;
        double x2 = to.x - stepX * 0.125;
        double z2 = to.z - stepZ * 0.125;
        int x = MathHelper.floor(x1);
        int z = MathHelper.floor(z1);

        if (stepX != 0 && stepZ != 0) {
            for (int step = 0; step <= Math.abs(x1 - x2); step++, x += stepX, z += stepZ) {
                if (phase == BACKGROUND) {
                    this.tiles.fill(x - 1, z, x + 1, z + 1, OUTLINE);
                    this.tiles.fill(x, z - 1, x, z + 2, OUTLINE);
                    continue;
                }
                this.paint(x, z, from.y, this.main);
                if (this.height(x, z + 1) < alpha(from.y)) {
                    this.tiles.set(x, z + 1, mark(this.darker, from.y));
                }
            }
            return;
        }

        if (phase == BACKGROUND) {
            int minX = MathHelper.floor(Math.min(x1, x2));
            int minZ = MathHelper.floor(Math.min(z1, z2));
            int maxX = MathHelper.floor(Math.max(x1, x2));
            int maxZ = MathHelper.floor(Math.max(z1, z2));
            this.tiles.fill(minX - 1, minZ, maxX + 1, maxZ, OUTLINE);
            this.tiles.fill(minX, minZ - 1, maxX, maxZ + 1, OUTLINE);
            return;
        }
        double length = Math.max(Math.abs(x1 - x2), Math.abs(z1 - z2));
        for (int step = 0; step <= length; step++, x += stepX, z += stepZ) {
            this.paint(x, z, from.y + (to.y - from.y) * step / length, this.main);
        }
    }

    private void curve(BezierConnection turn, int phase) {
        if (phase == STRAIGHTS) {
            return;
        }
        Map<Long, Double> pixels = rasterise(turn);
        BlockPos origin = turn.positions.first();
        for (boolean smoothing : new boolean[] { false, true }) {
            pixels.forEach((key, height) -> {
                int x = origin.getX() + (int) (key >> 32);
                int z = origin.getZ() + (int) key.longValue();
                double y = Math.floor(origin.getY() + height + 0.5);
                if (phase == BACKGROUND) {
                    this.tiles.fill(x - 1, z, x + 1, z, OUTLINE);
                    this.tiles.fill(x, z - 1, x, z + 1, OUTLINE);
                } else if (!smoothing) {
                    this.paint(x, z, y, this.main);
                } else {
                    this.smooth(x, z, y);
                }
            });
            if (phase == BACKGROUND) {
                return;
            }
        }
    }

    /** Fills the step under a diagonal run of a curve in the darker colour. */
    private void smooth(int x, int z, double y) {
        int alpha = alpha(y);
        if (!this.is(x + 1, z + 1, this.main, alpha) && !this.is(x - 1, z + 1, this.main, alpha)) {
            return;
        }
        int below = this.height(x, z + 1);
        if (below > 0 && below != alpha) {
            this.crossings.add(new int[] { x, z });
        }
        if (below >= alpha) {
            return;
        }
        this.tiles.set(x, z + 1, mark(this.darker, y));
        for (int[] at : new int[][] { { x + 1, z + 1 }, { x - 1, z + 1 }, { x, z + 2 } }) {
            if (this.tiles.get(at[0], at[1]) == 0) {
                this.tiles.set(at[0], at[1], OUTLINE);
            }
        }
    }

    /** Paints a pixel of track unless something higher is there already. */
    private void paint(int x, int z, double y, int colour) {
        int there = this.height(x, z);
        int alpha = alpha(y);
        if (there > 0 && there != alpha) {
            this.crossings.add(new int[] { x, z });
        }
        if (there <= alpha) {
            this.tiles.set(x, z, mark(colour, y));
        }
    }

    /** Puts a shadow on whatever passes under each crossing. */
    private void shadeCrossings() {
        for (int[] crossing : this.crossings) {
            int height = this.height(crossing[0], crossing[1]);
            for (int x = crossing[0] - 2; height > 0 && x <= crossing[0] + 2; x++) {
                for (int z = crossing[1] - 2; z <= crossing[1] + 2; z++) {
                    int pixel = this.tiles.get(x, z);
                    if (this.height(x, z) >= height) {
                        continue;
                    }
                    if ((pixel & 0xFFFFFF) == (this.main & 0xFFFFFF)) {
                        this.tiles.set(x, z, height << 24 | this.darker & 0xFFFFFF);
                    } else if ((pixel & 0xFFFFFF) == (this.darker & 0xFFFFFF)) {
                        this.tiles.set(x, z, height << 24 | this.shadow & 0xFFFFFF);
                    }
                }
            }
        }
    }

    private boolean is(int x, int z, int colour, int alpha) {
        return (this.tiles.get(x, z) & 0xFFFFFF) == (colour & 0xFFFFFF) && Math.abs(this.height(x, z) - alpha) <= 1;
    }

    /** The alpha of the track at a pixel, or zero where there is none. */
    private int height(int x, int z) {
        int pixel = this.tiles.get(x, z);
        return (pixel & 0xFFFFFF) == 0 ? 0 : pixel >>> 24;
    }

    private static int alpha(double y) {
        return MathHelper.clamp(32 + MathHelper.floor(y / 4), 1, 255);
    }

    private static int mark(int colour, double y) {
        return alpha(y) << 24 | colour & 0xFFFFFF;
    }

    /**
     * The pixels a curve passes over, keyed by x and z from its first block, with the lowest height
     * at each. A pixel that would double up a corner of the line is left out.
     */
    private static Map<Long, Double> rasterise(BezierConnection turn) {
        BlockPos origin = turn.positions.first();
        Vec3d corner = new Vec3d(origin);
        Vec3d end1 = turn.starts.first().subtract(corner).add(0, 3 / 16.0, 0);
        Vec3d end2 = turn.starts.second().subtract(corner).add(0, 3 / 16.0, 0);
        Vec3d handle1 = end1.add(turn.axes.first().scale(turn.getHandleLength()));
        Vec3d handle2 = end2.add(turn.axes.second().scale(turn.getHandleLength()));
        Vec3d centre = end1.add(end2).scale(0.5);

        Map<Long, Double> pixels = new LinkedHashMap<>();
        long[] last = new long[3];
        int held = 0;
        for (int i = 0; i < turn.getSegmentCount(); i++) {
            double t = (turn.getSegmentT(i) + turn.getSegmentT(i + 1)) / 2;
            Vec3d at = VecHelper.bezier(end1, end2, handle1, handle2, t);
            long key = (long) MathHelper.floor(at.x) << 32 | MathHelper.floor(at.z) & 0xFFFFFFFFL;
            Double there = pixels.get(key);
            if (there != null) {
                pixels.put(key, Math.min(there, at.y));
                continue;
            }
            pixels.put(key, at.y);
            if (held == 3) {
                boolean viaLast = doubled(last[1], last[0], key);
                boolean viaBefore = doubled(last[2], last[1], last[0]);
                boolean lastCloser = distance(last[0], centre) > distance(last[1], centre);
                if (viaBefore && (!viaLast || !lastCloser)) {
                    pixels.remove(last[1]);
                    last[1] = last[0];
                    last[0] = key;
                    continue;
                }
                if (viaLast && viaBefore) {
                    pixels.remove(last[0]);
                    last[0] = key;
                    continue;
                }
            }
            last[2] = last[1];
            last[1] = last[0];
            last[0] = key;
            held = Math.min(held + 1, 3);
        }
        return pixels;
    }

    private static double distance(long pixel, Vec3d to) {
        double x = (int) (pixel >> 32) + 0.5 - to.x;
        double z = (int) pixel + 0.5 - to.z;
        return x * x + z * z;
    }

    private static boolean doubled(long from, long via, long to) {
        int x1 = (int) (via >> 32) - (int) (from >> 32);
        int z1 = (int) via - (int) from;
        int x2 = (int) (to >> 32) - (int) (via >> 32);
        int z2 = (int) to - (int) via;
        return Math.abs(x1) + Math.abs(z1) == 1 && Math.abs(x2) + Math.abs(z2) == 1 && x1 != x2 && z1 != z2;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The shape the worldshaper works on. A brush takes up to three parameters: a size for each axis, a
 * radius and height, or a search range with two flags for the brushes that follow the terrain.
 */
public enum TerrainBrush {

    CUBOID("generic.width", "generic.height", "generic.length") {
        @Override
        public int min(int index) {
            return 1;
        }

        @Override
        public int max(int index) {
            return 32;
        }

        @Override
        public List<BlockPos> gather(World world, BlockPos target, EnumFacing face, int[] params,
                                     TerrainTool tool) {
            List<BlockPos> positions = new ArrayList<>();
            for (int x = (params[0] - 1) / -2; x <= params[0] / 2; x++) {
                for (int y = (params[1] - 1) / -2; y <= params[1] / 2; y++) {
                    for (int z = (params[2] - 1) / -2; z <= params[2] / 2; z++) {
                        positions.add(target.add(x, y, z));
                    }
                }
            }
            return positions;
        }

        @Override
        public BlockPos offset(EnumFacing face, int[] params, PlacementOption option) {
            if (option == PlacementOption.MERGED) {
                return BlockPos.ORIGIN;
            }
            boolean negative = face.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE;
            int extra = option == PlacementOption.ATTACHED ? negative ? 2 : 1 : 0;
            int size = params[face.getAxis() == EnumFacing.Axis.X ? 0
                : face.getAxis() == EnumFacing.Axis.Y ? 1 : 2];
            return along(face, (size + extra) / 2, option);
        }
    },

    SPHERE("generic.radius") {
        @Override
        public int max(int index) {
            return 10;
        }

        @Override
        public List<BlockPos> gather(World world, BlockPos target, EnumFacing face, int[] params,
                                     TerrainTool tool) {
            int radius = params[0];
            double limit = (radius + 0.5D) * (radius + 0.5D);
            List<BlockPos> positions = new ArrayList<>();
            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + y * y + z * z < limit) {
                            positions.add(target.add(x, y, z));
                        }
                    }
                }
            }
            return positions;
        }

        @Override
        public BlockPos offset(EnumFacing face, int[] params, PlacementOption option) {
            if (option == PlacementOption.MERGED) {
                return BlockPos.ORIGIN;
            }
            return along(face, params[0] + (option == PlacementOption.ATTACHED ? 1 : 0), option);
        }
    },

    CYLINDER("generic.radius", "generic.height") {
        @Override
        public int min(int index) {
            return index == 0 ? 0 : 1;
        }

        @Override
        public int max(int index) {
            return 8;
        }

        @Override
        public List<BlockPos> gather(World world, BlockPos target, EnumFacing face, int[] params,
                                     TerrainTool tool) {
            int radius = params[0];
            double limit = (radius + 0.42D) * (radius + 0.42D);
            List<BlockPos> positions = new ArrayList<>();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z >= limit) {
                        continue;
                    }
                    for (int layer = 0; layer < params[1]; layer++) {
                        positions.add(target.add(x, layer - params[1] / 2, z));
                    }
                }
            }
            return positions;
        }

        @Override
        public BlockPos offset(EnumFacing face, int[] params, PlacementOption option) {
            if (option == PlacementOption.MERGED) {
                return BlockPos.ORIGIN;
            }
            boolean attached = option == PlacementOption.ATTACHED;
            if (face.getAxis() != EnumFacing.Axis.Y) {
                return along(face, params[0] + (attached ? 1 : 0), option);
            }
            boolean negative = face == EnumFacing.DOWN;
            int extra = attached ? negative ? 1 : 2 : negative ? 0 : -1;
            return along(face, (params[1] + extra) / 2, option);
        }
    },

    SURFACE("generic.range"),

    CLUSTER("generic.range");

    private final String[] labels;

    TerrainBrush(String... labels) {
        this.labels = labels;
    }

    /** How many of the parameters are numbers to choose. */
    public int params() {
        return this.labels.length;
    }

    public String label(int index) {
        return this.labels[index];
    }

    public int min(int index) {
        return this.followsTerrain() && index == 0 ? 1 : 0;
    }

    public int max(int index) {
        return this.followsTerrain() ? index == 0 ? 10 : 1 : 0;
    }

    /** Surface and cluster search outward from the block aimed at instead of having a shape. */
    public boolean followsTerrain() {
        return this == SURFACE || this == CLUSTER;
    }

    public boolean supports(TerrainTool tool) {
        return switch (this) {
            case SURFACE -> tool == TerrainTool.OVERLAY || tool == TerrainTool.REPLACE
                || tool == TerrainTool.CLEAR;
            case CLUSTER -> tool == TerrainTool.REPLACE || tool == TerrainTool.CLEAR;
            default -> true;
        };
    }

    /** How far the shape's middle moves off the block aimed at. */
    public BlockPos offset(EnumFacing face, int[] params, PlacementOption option) {
        return BlockPos.ORIGIN;
    }

    private static BlockPos along(EnumFacing face, int distance, PlacementOption option) {
        return BlockPos.ORIGIN.offset(face,
            option == PlacementOption.ATTACHED ? distance : -distance);
    }

    /**
     * For a brush that follows the terrain, the second parameter is 0 to search diagonals and the
     * third is 0 to carry on into other blocks.
     */
    public List<BlockPos> gather(World world, BlockPos target, EnumFacing face, int[] params,
                                 TerrainTool tool) {
        boolean surface = this == SURFACE;
        boolean diagonals = params[1] == 0;
        boolean anyBlock = params[2] == 0;
        boolean overlay = tool == TerrainTool.OVERLAY;
        List<BlockPos> offsets = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    int steps = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    int across = x * face.getXOffset() + y * face.getYOffset()
                        + z * face.getZOffset();
                    if (steps > 0 && (steps == 1 || diagonals) && (!surface || across == 0)) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }

        Block aimed = world.getBlockState(target).getBlock();
        // An overlay is laid on the blocks in front of the surface.
        BlockPos start = overlay ? target.offset(face) : target;
        double range = (double) params[0] * params[0];
        Deque<BlockPos> frontier = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> positions = new ArrayList<>();
        frontier.add(start);
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.poll();
            if (!seen.add(current) || current.distanceSq(start) >= range) {
                continue;
            }
            BlockPos under = overlay ? current.offset(face.getOpposite()) : current;
            IBlockState state = world.getBlockState(under);
            if (state.getBlock().isReplaceable(world, under)
                || !anyBlock && state.getBlock() != aimed) {
                continue;
            }
            if (overlay) {
                if (!world.getBlockState(current).getBlock().isReplaceable(world, current)) {
                    continue;
                }
                positions.add(under);
            } else {
                if (state.getBlockHardness(world, current) < 0
                    || surface && world.isSideSolid(current.offset(face), face.getOpposite())) {
                    continue;
                }
                positions.add(current);
            }
            for (BlockPos offset : offsets) {
                frontier.add(current.add(offset));
            }
        }
        return positions;
    }
}

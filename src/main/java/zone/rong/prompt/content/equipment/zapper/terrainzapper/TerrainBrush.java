/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/**
 * The shape the worldshaper covers around the block a player aims at.
 */
public enum TerrainBrush {

    CUBOID {
        @Override
        public List<BlockPos> gather(BlockPos center, int x, int y, int z) {
            List<BlockPos> positions = new ArrayList<>();
            for (int dx = -x / 2; dx <= x / 2; dx++) {
                for (int dy = -y / 2; dy <= y / 2; dy++) {
                    for (int dz = -z / 2; dz <= z / 2; dz++) {
                        positions.add(center.add(dx, dy, dz));
                    }
                }
            }
            return positions;
        }
    },

    SPHERE {
        @Override
        public List<BlockPos> gather(BlockPos center, int x, int y, int z) {
            List<BlockPos> positions = new ArrayList<>();
            int radius = x / 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                            positions.add(center.add(dx, dy, dz));
                        }
                    }
                }
            }
            return positions;
        }
    },

    CYLINDER {
        @Override
        public List<BlockPos> gather(BlockPos center, int x, int y, int z) {
            List<BlockPos> positions = new ArrayList<>();
            int radius = x / 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radius * radius) {
                        continue;
                    }
                    for (int dy = -y / 2; dy <= y / 2; dy++) {
                        positions.add(center.add(dx, dy, dz));
                    }
                }
            }
            return positions;
        }
    };

    public abstract List<BlockPos> gather(BlockPos center, int x, int y, int z);
}

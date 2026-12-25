/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What the worldshaper does to the blocks its brush covers.
 */
public enum TerrainTool {

    FILL {
        @Override
        public void apply(World world, List<BlockPos> positions, IBlockState state) {
            for (BlockPos pos : positions) {
                if (world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                    world.setBlockState(pos, state, 3);
                }
            }
        }
    },

    PLACE {
        @Override
        public void apply(World world, List<BlockPos> positions, IBlockState state) {
            for (BlockPos pos : positions) {
                world.setBlockState(pos, state, 3);
            }
        }
    },

    REPLACE {
        @Override
        public void apply(World world, List<BlockPos> positions, IBlockState state) {
            for (BlockPos pos : positions) {
                if (!world.isAirBlock(pos)) {
                    world.setBlockState(pos, state, 3);
                }
            }
        }
    },

    CLEAR {
        @Override
        public void apply(World world, List<BlockPos> positions, IBlockState state) {
            for (BlockPos pos : positions) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            }
        }

        @Override
        public boolean needsBlock() {
            return false;
        }
    },

    FLATTEN {
        @Override
        public void apply(World world, List<BlockPos> positions, IBlockState state) {
            int floor = positions.stream().mapToInt(BlockPos::getY).min().orElse(0);
            for (BlockPos pos : positions) {
                if (pos.getY() > floor) {
                    world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
                }
            }
        }

        @Override
        public boolean needsBlock() {
            return false;
        }
    };

    public abstract void apply(World world, List<BlockPos> positions, IBlockState state);

    /** False for the tools that only take blocks away. */
    public boolean needsBlock() {
        return true;
    }
}

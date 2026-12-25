/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.saw;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockChorusFlower;
import net.minecraft.block.BlockChorusPlant;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockHugeMushroom;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockReed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Takes down whatever the block a saw just cut was holding up: the rest of a trunk and its leaves,
 * a cactus, sugar cane or a chorus plant.
 */
public final class TreeCutter {

    /** How far from wood vanilla lets a leaf live. */
    private static final int LEAF_REACH = 4;

    private TreeCutter() {}

    /**
     * @param cut    where the saw broke a block, which is air by now
     * @param broken what was there
     * @param drop   takes each drop and the position it came from
     */
    public static void fell(World world, BlockPos cut, IBlockState broken, BiConsumer<BlockPos, ItemStack> drop) {
        if (isVerticalPlant(broken)) {
            List<BlockPos> stalk = new ArrayList<>();
            for (BlockPos pos = cut.up(); isVerticalPlant(world.getBlockState(pos)); pos = pos.up()) {
                stalk.add(0, pos);
            }
            destroy(world, stalk, 0.5F, drop);
            return;
        }
        if (isChorus(broken)) {
            List<BlockPos> plant = chorus(world, cut.up());
            destroy(world, plant, 0.5F, drop);
            return;
        }
        if (!isCutThrough(world, cut)) {
            return;
        }

        Set<BlockPos> logs = logs(world, cut);
        Set<BlockPos> cocoa = new LinkedHashSet<>();
        Set<BlockPos> foreign = new HashSet<>();
        Map<BlockPos, Integer> leaves = leaves(world, logs, foreign, cocoa);
        // A leaf that another trunk is at least as close to stays with it.
        leaves(world, foreign, new HashSet<>(), new HashSet<>()).forEach((pos, distance) -> {
            Integer own = leaves.get(pos);
            if (own != null && distance <= own) {
                leaves.remove(pos);
            }
        });
        for (BlockPos log : logs) {
            for (BlockPos pos : BlockPos.getAllInBox(log.add(-3, 0, -3), log.add(3, 1, 3))) {
                IBlockState state = world.getBlockState(pos);
                if (isMushroomCap(state) && Math.max(Math.abs(pos.getX() - cut.getX()),
                    Math.abs(pos.getZ() - cut.getZ())) <= 3) {
                    leaves.put(pos, 0);
                }
            }
        }

        destroy(world, cocoa, 1 / 32.0F, drop);
        destroy(world, logs, 0.5F, drop);
        destroy(world, leaves.keySet(), 0.125F, drop);
    }

    private static boolean isVerticalPlant(IBlockState state) {
        return state.getBlock() instanceof BlockCactus || state.getBlock() instanceof BlockReed;
    }

    static boolean isChorus(IBlockState state) {
        return state.getBlock() instanceof BlockChorusPlant || state.getBlock() instanceof BlockChorusFlower;
    }

    static boolean isLog(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock().isWood(world, pos) || state.getBlock() instanceof BlockHugeMushroom
            && !isMushroomCap(state);
    }

    private static boolean isMushroomCap(IBlockState state) {
        if (!(state.getBlock() instanceof BlockHugeMushroom)) {
            return false;
        }
        BlockHugeMushroom.EnumType variant = state.getValue(BlockHugeMushroom.VARIANT);
        return variant != BlockHugeMushroom.EnumType.STEM && variant != BlockHugeMushroom.EnumType.ALL_STEM;
    }

    /** Whether nothing above the cut still stands on a log of its own, as on a two wide trunk. */
    private static boolean isCutThrough(World world, BlockPos cut) {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>(List.of(cut, cut.up()));
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.remove();
            if (!visited.add(pos) || !isLog(world, pos)) {
                continue;
            }
            boolean lowest = pos.getY() == cut.getY();
            if (!lowest && !cut.equals(pos.down()) && isLog(world, pos.down())) {
                return false;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side != EnumFacing.DOWN && (side != EnumFacing.UP || lowest)) {
                    frontier.add(pos.offset(side));
                }
            }
        }
        return true;
    }

    /** Every log reached from the cut by stepping level or up, diagonals included. */
    private static Set<BlockPos> logs(World world, BlockPos cut) {
        Set<BlockPos> logs = new LinkedHashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        visited.add(cut);
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
        addNeighbours(cut, frontier);
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.remove();
            if (visited.add(pos) && isLog(world, pos)) {
                logs.add(pos);
                addNeighbours(pos, frontier);
            }
        }
        return logs;
    }

    private static void addNeighbours(BlockPos pos, Collection<BlockPos> frontier) {
        for (BlockPos next : BlockPos.getAllInBox(pos.add(-1, 0, -1), pos.add(1, 1, 1))) {
            frontier.add(next);
        }
    }

    /**
     * The natural leaves hanging off these logs, each with its distance from the nearest one. Other
     * logs and cocoa met on the way are collected too.
     */
    private static Map<BlockPos, Integer> leaves(World world, Set<BlockPos> logs, Set<BlockPos> otherLogs,
                                                 Set<BlockPos> cocoa) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>(logs);
        while (!frontier.isEmpty()) {
            BlockPos from = frontier.remove();
            int distance = distances.getOrDefault(from, 0) + 1;
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos pos = from.offset(side);
                if (logs.contains(pos) || distances.containsKey(pos)) {
                    continue;
                }
                IBlockState state = world.getBlockState(pos);
                if (state.getBlock() instanceof BlockCocoa) {
                    cocoa.add(pos);
                } else if (isLog(world, pos)) {
                    otherLogs.add(pos);
                } else if (distance <= LEAF_REACH && state.getBlock().isLeaves(state, world, pos)
                    && !isPlaced(state)) {
                    distances.put(pos, distance);
                    frontier.add(pos);
                }
            }
        }
        return distances;
    }

    private static boolean isPlaced(IBlockState state) {
        return state.getPropertyKeys().contains(BlockLeaves.DECAYABLE)
            && !state.getValue(BlockLeaves.DECAYABLE);
    }

    private static List<BlockPos> chorus(World world, BlockPos start) {
        List<BlockPos> plant = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>(List.of(start));
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.remove();
            if (visited.add(pos) && isChorus(world.getBlockState(pos))) {
                plant.add(0, pos);
                for (EnumFacing side : EnumFacing.VALUES) {
                    frontier.add(pos.offset(side));
                }
            }
        }
        return plant;
    }

    private static void destroy(World world, Collection<BlockPos> positions, float effectChance,
                                BiConsumer<BlockPos, ItemStack> drop) {
        for (BlockPos pos : positions) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock().isAir(state, world, pos)) {
                continue;
            }
            NonNullList<ItemStack> drops = NonNullList.create();
            state.getBlock().getDrops(drops, world, pos, state, 0);
            if (world.rand.nextFloat() < effectChance) {
                world.playEvent(2001, pos, Block.getStateId(state));
            }
            world.setBlockToAir(pos);
            drops.forEach(stack -> drop.accept(pos, stack));
        }
    }
}

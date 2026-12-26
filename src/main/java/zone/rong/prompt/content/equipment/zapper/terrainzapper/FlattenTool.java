/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Smooths the terrain inside the brush. The surface facing the player is read as a height map,
 * blurred, and each column is raised or lowered to match.
 */
final class FlattenTool {

    private static final float[] KERNEL = { 0.06136F, 0.24477F, 0.38774F, 0.24477F, 0.06136F };

    private static final int UNKNOWN = Integer.MIN_VALUE;

    private static final int BURIED = Integer.MAX_VALUE;

    private FlattenTool() {}

    /** A column of the brush, told apart by its two coordinates across the face. */
    private record Column(int first, int second) {

        static Column of(BlockPos pos, EnumFacing.Axis axis) {
            return switch (axis) {
                case X -> new Column(pos.getZ(), pos.getY());
                case Y -> new Column(pos.getX(), pos.getZ());
                case Z -> new Column(pos.getX(), pos.getY());
            };
        }
    }

    static void apply(World world, List<BlockPos> positions, EnumFacing face) {
        EnumFacing.Axis axis = face.getAxis();
        int sign = face.getAxisDirection().getOffset();
        List<BlockPos> surfaces = new ArrayList<>();
        // Heights are kept counting toward the player, whichever way the face points.
        Map<Column, Integer> heights = new HashMap<>();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (BlockPos pos : positions) {
            Column column = Column.of(pos, axis);
            if (replaceable(world, pos)) {
                heights.putIfAbsent(column, UNKNOWN);
                continue;
            }
            BlockPos surface = pos.offset(face);
            if (!replaceable(world, surface)) {
                heights.merge(column, BURIED, (old, buried) -> old == UNKNOWN ? buried : old);
                continue;
            }
            surfaces.add(surface);
            int height = coordinate(surface, axis) * sign;
            heights.merge(column, height,
                (old, found) -> old == UNKNOWN || old == BURIED ? found : Math.max(old, found));
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        if (surfaces.isEmpty()) {
            return;
        }

        Map<Column, Integer> known = new HashMap<>();
        for (Map.Entry<Column, Integer> entry : heights.entrySet()) {
            int height = entry.getValue();
            known.put(entry.getKey(),
                height == BURIED ? highest + 2 : height == UNKNOWN ? lowest - 2 : height);
        }
        for (BlockPos surface : surfaces) {
            Column column = Column.of(surface, axis);
            int height = coordinate(surface, axis) * sign;
            move(world, surface, face, height, blurred(known, column));
        }
    }

    private static int blurred(Map<Column, Integer> heights, Column column) {
        int own = heights.get(column);
        float sum = 0;
        for (int first = -2; first <= 2; first++) {
            for (int second = -2; second <= 2; second++) {
                sum += KERNEL[first + 2] * KERNEL[second + 2] * heights.getOrDefault(
                    new Column(column.first + first, column.second + second), own);
            }
        }
        return MathHelper.floor(sum + 0.5F);
    }

    /** Sinks or lifts a column one block at a time, its top block going with it. */
    private static void move(World world, BlockPos surface, EnumFacing face, int height,
                             int target) {
        // The surface position is the first open block, so the block itself is behind it.
        BlockPos top = surface;
        IBlockState state = world.getBlockState(top.offset(face.getOpposite()));
        while (height > target) {
            BlockPos block = top.offset(face.getOpposite());
            world.setBlockState(block.offset(face.getOpposite()), state, 3);
            world.setBlockState(block, Blocks.AIR.getDefaultState(), 3);
            top = block;
            height--;
        }
        while (height < target) {
            BlockPos block = top.offset(face.getOpposite());
            world.setBlockState(top, state, 3);
            world.setBlockState(block, world.getBlockState(block.offset(face.getOpposite())), 3);
            top = top.offset(face);
            height++;
        }
    }

    private static boolean replaceable(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos);
    }

    private static int coordinate(BlockPos pos, EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> pos.getX();
            case Y -> pos.getY();
            case Z -> pos.getZ();
        };
    }
}

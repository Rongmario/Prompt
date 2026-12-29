/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockWall;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.decoration.girder.GirderBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Lays the block held in the other hand under track as it is placed. */
final class TrackPaver {

    private static final double RAIL = 0.97D;

    private static final double DIAGONAL_FILL = 0.45D;

    private TrackPaver() {}

    /**
     * @param state what fills a whole place, a double slab where a slab is held
     * @param slab  the held slab, which curves lay at half heights
     */
    record Paving(IBlockState state, @Nullable IBlockState slab) {

        /** Walls and girders only run along the edges of straight track. */
        private boolean wallLike() {
            return this.state.getBlock() instanceof BlockWall || this.state.getBlock() instanceof GirderBlock;
        }
    }

    /** What the off hand paves with, or null when it holds nothing that can carry track. */
    static @Nullable Paving paving(World world, EntityPlayer player) {
        ItemStack held = player.getHeldItemOffhand();
        if (!(held.getItem() instanceof ItemBlock item)
            || item.getBlock() instanceof ITrackBlock) {
            return null;
        }
        int meta = item.getMetadata(held.getMetadata());
        IBlockState state = item.getBlock().getStateFromMeta(meta);
        if (item.getBlock().hasTileEntity(state)
            || state.getCollisionBoundingBox(world, player.getPosition()) == Block.NULL_AABB) {
            return null;
        }
        return item instanceof ItemSlab slab ? new Paving(slab.doubleSlab.getStateFromMeta(meta), state)
            : new Paving(state, null);
    }

    /** How many of the held item the block takes. */
    static int cost(IBlockState state) {
        return state.getBlock() instanceof BlockSlab slab && slab.isDouble() ? 2 : 1;
    }

    /** The places paving would fill, and what goes in each. */
    static Map<BlockPos, IBlockState> plan(World world, Paving paving, TrackPlacement.Info info) {
        Map<BlockPos, IBlockState> plan = new LinkedHashMap<>();
        boolean curved = info.curve != null;
        straight(plan, paving, info.pos1.down(), info.axis1, curved ? info.extent1 + 1 : info.extent1);
        straight(plan, paving, info.pos2.down(), info.axis2, curved ? info.extent2 + 1 : info.extent2);
        if (curved && !paving.wallLike()) {
            curve(plan, paving, info.curve);
        }
        plan.entrySet().removeIf(entry -> {
            IBlockState there = world.getBlockState(entry.getKey());
            return there.getBlock() == entry.getValue().getBlock()
                || !there.getBlock().isReplaceable(world, entry.getKey());
        });
        return plan;
    }

    private static void straight(Map<BlockPos, IBlockState> plan, Paving paving, BlockPos start, Vec3d axis,
                                 int extent) {
        IBlockState state = paving.state();
        if (state.getBlock() instanceof GirderBlock && axis.y == 0 && axis.x * axis.z == 0) {
            state = state.withProperty(GirderBlock.AXIS,
                axis.x != 0 ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
        }
        Vec3d center = VecHelper.getCenterOf(start);
        Vec3d across = axis.crossProduct(new Vec3d(0, 1, 0));
        Vec3d side = across.normalize().scale(DIAGONAL_FILL);
        Vec3d ahead = axis.normalize().scale(DIAGONAL_FILL);
        for (int i = 0; i < extent; i++) {
            Vec3d main = center.add(axis.scale(i));
            plan.putIfAbsent(new BlockPos(main.add(across)), state);
            plan.putIfAbsent(new BlockPos(main.subtract(across)), state);
            if (paving.wallLike()) {
                continue;
            }
            plan.putIfAbsent(new BlockPos(main), state);
            // A diagonal run of blocks leaves notches beside it.
            if (i < extent - 1) {
                plan.putIfAbsent(new BlockPos(main.add(side).add(ahead)), state);
                plan.putIfAbsent(new BlockPos(main.subtract(side).add(ahead)), state);
            }
            if (i > 0) {
                plan.putIfAbsent(new BlockPos(main.add(side).subtract(ahead)), state);
                plan.putIfAbsent(new BlockPos(main.subtract(side).subtract(ahead)), state);
            }
        }
    }

    /** Under both rails and the middle, at the lowest height the curve passes over each column. */
    private static void curve(Map<BlockPos, IBlockState> plan, Paving paving, BezierConnection curve) {
        int segments = curve.getSegmentCount();
        Map<BlockPos, Double> heights = new LinkedHashMap<>();
        for (int i = 0; i < segments; i++) {
            double t = curve.getSegmentT(i) + 0.5D / segments;
            Vec3d up = curve.faceNormal(t);
            Vec3d side = up.crossProduct(curve.derivative(t).normalize()).normalize().scale(RAIL);
            Vec3d below = curve.getPosition(t).add(0, 3 / 16.0D, 0).subtract(up.scale(1.125D));
            for (Vec3d at : new Vec3d[] { below.add(side), below.subtract(side), below }) {
                heights.merge(new BlockPos(at.x, 0, at.z), at.y, Math::min);
            }
        }
        heights.forEach((column, height) -> {
            int floor = MathHelper.floor(height);
            BlockPos pos = new BlockPos(column.getX(), floor, column.getZ());
            if (paving.slab() == null || height - floor < 0.5D) {
                plan.putIfAbsent(pos, paving.state());
                return;
            }
            plan.putIfAbsent(pos.up(), paving.slab().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.BOTTOM));
            plan.putIfAbsent(pos, paving.slab().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP));
        });
    }
}

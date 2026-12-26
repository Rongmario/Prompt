/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Lays the block held in the other hand under track as it is placed. */
final class TrackPaver {

    private static final double RAIL = 0.97D;

    private TrackPaver() {}

    /** What the off hand paves with, or null when it holds nothing that can carry track. */
    static @Nullable IBlockState paving(EntityPlayer player) {
        ItemStack held = player.getHeldItemOffhand();
        if (!(held.getItem() instanceof ItemBlock item)
            || item.getBlock() instanceof ITrackBlock) {
            return null;
        }
        IBlockState state =
            item.getBlock().getStateFromMeta(item.getMetadata(held.getMetadata()));
        return state.isFullCube() ? state : null;
    }

    /** The places under a straight run of {@code extent} track blocks. */
    static void straight(Set<BlockPos> under, BlockPos start, Vec3d axis, int extent) {
        for (int i = 0; i < extent; i++) {
            BlockPos track = start.add(new BlockPos(axis.scale(i)));
            under.add(track.down());
            // A diagonal run of blocks leaves notches beside it.
            if (axis.x != 0 && axis.z != 0 && i < extent - 1) {
                under.add(track.down().add((int) axis.x, 0, 0));
                under.add(track.down().add(0, 0, (int) axis.z));
            }
        }
    }

    /** The places under both rails and the middle of a curve. */
    static void curve(Set<BlockPos> under, BezierConnection curve) {
        int steps = curve.getSegmentCount() * 2;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3d up = curve.getNormal(t);
            Vec3d along = curve.getPosition(Math.min(1, t + 0.01D))
                .subtract(curve.getPosition(Math.max(0, t - 0.01D)));
            Vec3d side = up.crossProduct(along).normalize();
            Vec3d below = curve.getPosition(t).subtract(up.scale(1.125D));
            for (int rail = -1; rail <= 1; rail++) {
                under.add(new BlockPos(below.add(side.scale(rail * RAIL))));
            }
        }
    }

    /** The places of {@code under} that paving would still fill. */
    static Set<BlockPos> free(World world, Set<BlockPos> under) {
        Set<BlockPos> free = new LinkedHashSet<>();
        for (BlockPos pos : under) {
            if (world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                free.add(pos);
            }
        }
        return free;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.Set;
import java.util.LinkedHashSet;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.foundation.utility.Couple;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.TrainsConfig;

/**
 * Joins the piece of track picked first to a second one: straight runs out of both ends, and a
 * curve for whatever is left between them.
 */
public final class TrackPlacement {

    private static final String FROM = "ConnectingFrom";

    private TrackPlacement() {}

    /** The end a connection starts at, remembered on the track item. */
    public record ConnectingFrom(BlockPos pos, Vec3d axis, Vec3d normal, Vec3d end) {

        public static @Nullable ConnectingFrom of(ItemStack stack) {
            NBTTagCompound tag = stack.getSubCompound(FROM);
            if (tag == null) {
                return null;
            }
            return new ConnectingFrom(BlockPos.fromLong(tag.getLong("Pos")), readVec(tag, "Axis"),
                readVec(tag, "Normal"), readVec(tag, "End"));
        }

        public void write(ItemStack stack) {
            NBTTagCompound tag = stack.getOrCreateSubCompound(FROM);
            tag.setLong("Pos", this.pos.toLong());
            writeVec(tag, "Axis", this.axis);
            writeVec(tag, "Normal", this.normal);
            writeVec(tag, "End", this.end);
        }

        public static void clear(ItemStack stack) {
            stack.removeSubCompound(FROM);
        }

        private static Vec3d readVec(NBTTagCompound tag, String key) {
            return new Vec3d(tag.getDouble(key + "X"), tag.getDouble(key + "Y"),
                tag.getDouble(key + "Z"));
        }

        private static void writeVec(NBTTagCompound tag, String key, Vec3d vec) {
            tag.setDouble(key + "X", vec.x);
            tag.setDouble(key + "Y", vec.y);
            tag.setDouble(key + "Z", vec.z);
        }
    }

    /** What a connection would take and place, or why it cannot be made. */
    public static final class Info {

        public boolean valid;
        public @Nullable String message;
        public @Nullable BezierConnection curve;
        public int requiredTracks;
        public int extent1;
        public int extent2;
        public Vec3d end1;
        public Vec3d end2;
        public Vec3d axis1;
        public Vec3d axis2;
        public Vec3d normal1;
        public Vec3d normal2;
        public BlockPos pos1;
        public BlockPos pos2;

        private Info fail(String message) {
            this.message = "prompt.track." + message;
            return this;
        }
    }

    /**
     * Works out the connection from the start on {@code stack} to the track at {@code pos2}, and
     * builds it when {@code apply} is set. {@code state2} need not be in the world yet.
     */
    public static Info tryConnect(World world, EntityPlayer player, BlockPos pos2,
                                  IBlockState state2, ItemStack stack, boolean maximiseTurn,
                                  boolean apply) {
        Info info = new Info();
        ConnectingFrom from = ConnectingFrom.of(stack);
        if (from == null) {
            return info.fail("second_point");
        }

        TrackBlock track = (TrackBlock) state2.getBlock();
        Vec3d axis2 = nearestAxis(state2, player.getLookVec());
        Vec3d normal2 = track.getUpNormal(world, pos2, state2).normalize();
        Vec3d normed2 = axis2.normalize();
        Vec3d end2 = track.getCurveStart(pos2, state2, axis2);

        BlockPos pos1 = from.pos();
        Vec3d axis1 = from.axis();
        Vec3d normed1 = axis1.normalize();
        Vec3d end1 = from.end();
        Vec3d normal1 = from.normal();
        IBlockState state1 = world.getBlockState(pos1);

        info.pos1 = pos1;
        info.pos2 = pos2;
        info.end1 = end1;
        info.end2 = end2;
        info.axis1 = axis1;
        info.axis2 = axis2;
        info.normal1 = normal1;
        info.normal2 = normal2;

        if (pos1.equals(pos2)) {
            return info.fail("second_point");
        }
        int maxLength = TrainsConfig.MAX_TRACK_PLACEMENT_LENGTH;
        if (pos1.distanceSq(pos2) > maxLength * maxLength) {
            return info.fail("too_far");
        }
        if (!TrackBlock.isTrack(state1)) {
            return info.fail("original_missing");
        }

        if (axis1.dotProduct(end2.subtract(end1)) < 0) {
            info.axis1 = axis1 = axis1.scale(-1);
            normed1 = normed1.scale(-1);
            info.end1 = end1 = track.getCurveStart(pos1, state1, axis1);
        }

        double[] intersect = VecHelper.intersect(end1, end2, normed1, normed2, EnumFacing.Axis.Y);
        boolean parallel = intersect == null;
        boolean skipCurve = false;

        if (parallel && normed1.dotProduct(normed2) > 0
            || !parallel && (intersect[0] < 0 || intersect[1] < 0)) {
            info.axis2 = axis2 = axis2.scale(-1);
            normed2 = normed2.scale(-1);
            info.end2 = end2 = track.getCurveStart(pos2, state2, axis2);
        }

        Vec3d cross2 = normed2.crossProduct(new Vec3d(0, 1, 0));
        double angle = Math.atan2(normed2.z, normed2.x) - Math.atan2(normed1.z, normed1.x);
        double ascend = end2.y - end1.y;
        double absAscend = Math.abs(ascend);
        boolean slope = !normal1.equals(normal2);
        double distance = 0;

        if (parallel) {
            double[] sTest = VecHelper.intersect(end1, end2, normed1, cross2, EnumFacing.Axis.Y);
            if (sTest != null) {
                double t = Math.abs(sTest[0]);
                double u = Math.abs(sTest[1]);
                skipCurve = u < 1.0E-5D;

                if (!skipCurve && sTest[0] < 0) {
                    return info.fail("perpendicular");
                }
                if (skipCurve) {
                    distance = VecHelper.getCenterOf(pos1).distanceTo(VecHelper.getCenterOf(pos2));
                    info.extent1 = (int) Math.round((distance + 1) / axis1.length());
                } else {
                    if (Math.abs(ascend) > 1.0E-5D || normed1.y != 0) {
                        return info.fail("ascending_s_curve");
                    }
                    double target = u <= 1 ? 3 : u * 2;
                    if (t < target) {
                        return info.fail("too_sharp");
                    }
                    // Keeps S bends of one width the same size.
                    if (t > target && !maximiseTurn) {
                        int correction = (int) ((t - target) / axis1.length());
                        info.extent1 = correction / 2 + correction % 2;
                        info.extent2 = correction / 2;
                    }
                }
            }
        }

        if (slope) {
            if (!skipCurve) {
                return info.fail("slope_turn");
            }
            if (Math.abs(normal1.dotProduct(normal2)) < 1.0E-5D) {
                return info.fail("opposing_slopes");
            }
            if ((axis1.y < 0 || axis2.y > 0) && ascend > 0) {
                return info.fail("leave_slope_ascending");
            }
            if ((axis1.y > 0 || axis2.y < 0) && ascend < 0) {
                return info.fail("leave_slope_descending");
            }

            skipCurve = false;
            info.extent1 = 0;
            info.extent2 = 0;

            EnumFacing.Axis plane = Math.abs(axis1.x) < 1.0E-5D ? EnumFacing.Axis.X : EnumFacing.Axis.Z;
            intersect = VecHelper.intersect(end1, end2, normed1, normed2, plane);
            double dist1 = Math.abs(intersect[0] / axis1.length());
            double dist2 = Math.abs(intersect[1] / axis2.length());
            if (dist1 > dist2) {
                info.extent1 = (int) Math.round(dist1 - dist2);
            }
            if (dist2 > dist1) {
                info.extent2 = (int) Math.round(dist2 - dist1);
            }

            double turnSize = Math.min(dist1, dist2);
            if (intersect[0] < 0 || intersect[1] < 0 || turnSize < 2) {
                return info.fail("too_sharp");
            }
            if (turnSize > 2 && !maximiseTurn) {
                info.extent1 += turnSize - 2;
                info.extent2 += turnSize - 2;
            }
        }

        // A straight climb
        if (skipCurve && Math.abs(ascend) > 1.0E-5D) {
            int horizontal = info.extent1;
            if (axis1.y == 0 || Math.abs(absAscend + 1 - distance / axis1.length()) > 1.0E-5D) {
                if (axis1.y != 0 && axis1.y == -axis2.y) {
                    return info.fail("ascending_s_curve");
                }
                info.extent1 = 0;
                double minimum = Math.max(absAscend < 4 ? absAscend * 4 : absAscend * 3, 6)
                    / axis1.length();
                if (horizontal < minimum) {
                    return info.fail("too_steep");
                }
                if (horizontal > minimum && !maximiseTurn) {
                    int correction = (int) (horizontal - minimum);
                    info.extent1 = correction / 2 + correction % 2;
                    info.extent2 = correction / 2;
                }
                skipCurve = false;
            }
        }

        if (!parallel) {
            double degrees = Math.abs(Math.toDegrees(angle));
            if (degrees < 60 || degrees > 300) {
                return info.fail("turn_90");
            }

            intersect = VecHelper.intersect(end1, end2, normed1, normed2, EnumFacing.Axis.Y);
            double dist1 = Math.abs(intersect[0]);
            double dist2 = Math.abs(intersect[1]);
            double extra1 = dist1 > dist2 ? (dist1 - dist2) / axis1.length() : 0;
            double extra2 = dist2 > dist1 ? (dist2 - dist1) / axis2.length() : 0;

            double turnSize = Math.min(dist1, dist2) - 0.1D;
            boolean ninety = (degrees + 0.25D) % 90 < 1;
            if (intersect[0] < 0 || intersect[1] < 0) {
                return info.fail("too_sharp");
            }

            double minimum = ninety ? 7 : 3.25D;
            double fitsClimb = minimum + (ninety
                ? Math.max(0, absAscend - 3) * 2 : Math.max(0, absAscend - 1.5D) * 1.5D);
            if (turnSize < minimum) {
                return info.fail("too_sharp");
            }
            if (turnSize < fitsClimb) {
                return info.fail("too_steep");
            }
            if (!maximiseTurn) {
                extra1 += (turnSize - fitsClimb) / axis1.length();
                extra2 += (turnSize - fitsClimb) / axis2.length();
            }
            info.extent1 = (int) Math.floor(extra1);
            info.extent2 = (int) Math.floor(extra2);
        }

        Vec3d offset1 = axis1.scale(info.extent1);
        Vec3d offset2 = axis2.scale(info.extent2);
        if (!skipCurve) {
            info.curve = new BezierConnection(
                new Couple<>(pos1.add(new BlockPos(offset1)), pos2.add(new BlockPos(offset2))),
                new Couple<>(end1.add(offset1), end2.add(offset2)), new Couple<>(normed1, normed2),
                new Couple<>(normal1, normal2), true, false);
        }

        placeTracks(world, info, state1, state2, false);
        if (!player.capabilities.isCreativeMode && countTracks(player) < info.requiredTracks) {
            return info.fail("not_enough_tracks");
        }
        IBlockState paving = TrackPaver.paving(player);
        Set<BlockPos> pavement =
            paving == null ? Set.of() : TrackPaver.free(world, under(info));
        ItemStack offhand = player.getHeldItemOffhand();
        if (!player.capabilities.isCreativeMode && paving != null
            && countOf(player, offhand) < pavement.size()) {
            return info.fail("not_enough_pavement");
        }
        info.valid = true;
        if (apply) {
            placeTracks(world, info, state1, state2, true);
            if (paving != null) {
                pave(world, player, paving, pavement);
            }
        }
        return info;
    }

    private static Set<BlockPos> under(Info info) {
        Set<BlockPos> under = new LinkedHashSet<>();
        boolean curved = info.curve != null;
        TrackPaver.straight(under, info.pos1, info.axis1, curved ? info.extent1 + 1 : info.extent1);
        TrackPaver.straight(under, info.pos2, info.axis2, curved ? info.extent2 + 1 : info.extent2);
        if (curved) {
            TrackPaver.curve(under, info.curve);
        }
        return under;
    }

    private static int countOf(EntityPlayer player, ItemStack like) {
        int count = like.getCount();
        for (ItemStack stack : player.inventory.mainInventory) {
            if (ItemStack.areItemsEqual(stack, like)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Places the pavement, spending the rest of the inventory before the hand that chose it. */
    private static void pave(World world, EntityPlayer player, IBlockState paving,
                             Set<BlockPos> pavement) {
        ItemStack chosen = player.getHeldItemOffhand().copy();
        int owed = pavement.size();
        pavement.forEach(pos -> world.setBlockState(pos, paving, 3));
        if (player.capabilities.isCreativeMode) {
            return;
        }
        for (ItemStack stack : player.inventory.mainInventory) {
            if (owed > 0 && ItemStack.areItemsEqual(stack, chosen)) {
                int taken = Math.min(owed, stack.getCount());
                stack.shrink(taken);
                owed -= taken;
            }
        }
        player.getHeldItemOffhand().shrink(owed);
    }

    /** Whichever way along the track on a block points closest to the player's back. */
    public static Vec3d nearestAxis(IBlockState state, Vec3d look) {
        Vec3d best = Vec3d.ZERO;
        double bestDistance = Double.MAX_VALUE;
        for (Vec3d axis : state.getValue(TrackBlock.SHAPE).getAxes()) {
            for (int sign : new int[] { 1, -1 }) {
                double distance = axis.normalize().distanceTo(look.scale(sign));
                if (distance <= bestDistance) {
                    bestDistance = distance;
                    best = axis;
                }
            }
        }
        return look.dotProduct(new Vec3d(best.x, 0, best.z)) < 0 ? best.scale(-1) : best;
    }

    private static void placeTracks(World world, Info info, IBlockState state1, IBlockState state2,
                                    boolean apply) {
        info.requiredTracks = 0;

        for (boolean first : new boolean[] { true, false }) {
            int extent = first ? info.extent1 : info.extent2;
            Vec3d axis = first ? info.axis1 : info.axis2;
            BlockPos pos = first ? info.pos1 : info.pos2;
            IBlockState placed = plain(first ? state1 : state2);

            for (int i = 0; i < (info.curve != null ? extent + 1 : extent); i++) {
                BlockPos at = pos.add(new BlockPos(axis.scale(i)));
                IBlockState there = world.getBlockState(at);
                boolean replaceable = there.getBlock().isReplaceable(world, at);
                if (replaceable) {
                    info.requiredTracks++;
                }
                if (!apply) {
                    continue;
                }
                if (TrackBlock.isTrack(there)) {
                    TrackShape crossing = TrackShape.combine(there.getValue(TrackBlock.SHAPE),
                        placed.getValue(TrackBlock.SHAPE));
                    if (crossing != null) {
                        world.setBlockState(at, there.withProperty(TrackBlock.SHAPE, crossing), 3);
                    }
                } else if (replaceable) {
                    world.setBlockState(at, placed, 3);
                }
            }
        }

        BezierConnection curve = info.curve;
        if (curve != null) {
            TrackBlockEntity existing =
                world.getTileEntity(curve.positions.first()) instanceof TrackBlockEntity track
                    ? track : null;
            if (existing == null || !existing.getConnections().containsKey(curve.getKey())) {
                info.requiredTracks += curve.getTrackItemCost();
            }
        }
        if (!apply) {
            return;
        }

        if (curve != null) {
            TrackBlockEntity first = curveEnd(world, curve.positions.first(), state1);
            TrackBlockEntity second = curveEnd(world, curve.positions.second(), state2);
            if (first != null && second != null) {
                first.addConnection(curve);
                second.addConnection(curve.secondary());
            }
        }
        TrackPropagator.onRailAdded(world, info.pos1, world.getBlockState(info.pos1));
        TrackPropagator.onRailAdded(world, info.pos2, world.getBlockState(info.pos2));
    }

    private static IBlockState plain(IBlockState state) {
        return AllBlocks.TRACK.getDefaultState()
            .withProperty(TrackBlock.SHAPE, state.getValue(TrackBlock.SHAPE));
    }

    private static @Nullable TrackBlockEntity curveEnd(World world, BlockPos pos,
                                                       IBlockState like) {
        if (!TrackBlock.isTrack(world.getBlockState(pos))) {
            world.setBlockState(pos, plain(like), 3);
        }
        return TrackBlockEntity.getOrCreate(world, pos);
    }

    private static int countTracks(EntityPlayer player) {
        Item track = Item.getItemFromBlock(AllBlocks.TRACK.get());
        int count = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack.getItem() == track) {
                count += stack.getCount();
            }
        }
        ItemStack offhand = player.getHeldItemOffhand();
        return offhand.getItem() == track ? count + offhand.getCount() : count;
    }

    /** Takes the track a connection used, the held stack last. */
    static void consumeTracks(EntityPlayer player, ItemStack held, int amount) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != held && stack.getItem() == held.getItem()) {
                int taken = Math.min(amount, stack.getCount());
                stack.shrink(taken);
                amount -= taken;
            }
        }
        int taken = Math.min(amount, held.getCount());
        held.shrink(taken);
        amount -= taken;
        ItemStack offhand = player.getHeldItemOffhand();
        if (offhand.getItem() == held.getItem()) {
            offhand.shrink(Math.min(amount, offhand.getCount()));
        }
    }
}

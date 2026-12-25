/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Walks the blocks along a ray and stops at the first one a predicate accepts.
 *
 * <p>Vanilla's own ray trace reads the world, which is exactly what a contraption's blocks are not
 * in. This is the same voxel traversal with the world lookup replaced by a callback.
 */
public final class RaycastHelper {

    /** The traversal gives up rather than running forever on a degenerate ray. */
    private static final int MAX_STEPS = 200;

    private RaycastHelper() {}

    /** Where a player is looking, at the given range. */
    public static Vec3d getTraceTarget(EntityPlayer player, double range, Vec3d origin) {
        float pitch = player.rotationPitch;
        float yaw = player.rotationYaw;
        float cosYaw = MathHelper.cos(-yaw * ((float) Math.PI / 180.0F) - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * ((float) Math.PI / 180.0F) - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitch * ((float) Math.PI / 180.0F));
        float sinPitch = MathHelper.sin(-pitch * ((float) Math.PI / 180.0F));
        return origin.add(sinYaw * cosPitch * range, sinPitch * range, cosYaw * cosPitch * range);
    }

    public static @Nullable PredicateTraceResult rayTraceUntil(Vec3d start, Vec3d end,
                                                               Predicate<BlockPos> predicate) {
        if (isNaN(start) || isNaN(end)) {
            return null;
        }

        int endX = MathHelper.floor(end.x);
        int endY = MathHelper.floor(end.y);
        int endZ = MathHelper.floor(end.z);
        int x = MathHelper.floor(start.x);
        int y = MathHelper.floor(start.y);
        int z = MathHelper.floor(start.z);

        BlockPos.MutableBlockPos current = new BlockPos.MutableBlockPos(x, y, z);
        if (predicate.test(current)) {
            return new PredicateTraceResult(current.toImmutable(),
                EnumFacing.getFacingFromVector(endX - x, endY - y, endZ - z));
        }

        Vec3d position = start;
        for (int step = 0; step < MAX_STEPS; step++) {
            if (x == endX && y == endY && z == endZ) {
                return new PredicateTraceResult();
            }

            // The next block boundary along each axis the ray is actually travelling on.
            boolean crossesX = true;
            boolean crossesY = true;
            boolean crossesZ = true;
            double planeX = 999.0D;
            double planeY = 999.0D;
            double planeZ = 999.0D;

            if (endX > x) {
                planeX = x + 1.0D;
            } else if (endX < x) {
                planeX = x;
            } else {
                crossesX = false;
            }

            if (endY > y) {
                planeY = y + 1.0D;
            } else if (endY < y) {
                planeY = y;
            } else {
                crossesY = false;
            }

            if (endZ > z) {
                planeZ = z + 1.0D;
            } else if (endZ < z) {
                planeZ = z;
            } else {
                crossesZ = false;
            }

            double deltaX = end.x - position.x;
            double deltaY = end.y - position.y;
            double deltaZ = end.z - position.z;
            double timeX = crossesX ? (planeX - position.x) / deltaX : 999.0D;
            double timeY = crossesY ? (planeY - position.y) / deltaY : 999.0D;
            double timeZ = crossesZ ? (planeZ - position.z) / deltaZ : 999.0D;

            // A negative zero would otherwise compare as the nearest crossing and stall the walk.
            timeX = timeX == -0.0D ? -1.0E-4D : timeX;
            timeY = timeY == -0.0D ? -1.0E-4D : timeY;
            timeZ = timeZ == -0.0D ? -1.0E-4D : timeZ;

            EnumFacing face;
            if (timeX < timeY && timeX < timeZ) {
                face = endX > x ? EnumFacing.WEST : EnumFacing.EAST;
                position = new Vec3d(planeX, position.y + deltaY * timeX, position.z + deltaZ * timeX);
            } else if (timeY < timeZ) {
                face = endY > y ? EnumFacing.DOWN : EnumFacing.UP;
                position = new Vec3d(position.x + deltaX * timeY, planeY, position.z + deltaZ * timeY);
            } else {
                face = endZ > z ? EnumFacing.NORTH : EnumFacing.SOUTH;
                position = new Vec3d(position.x + deltaX * timeZ, position.y + deltaY * timeZ, planeZ);
            }

            x = MathHelper.floor(position.x) - (face == EnumFacing.EAST ? 1 : 0);
            y = MathHelper.floor(position.y) - (face == EnumFacing.UP ? 1 : 0);
            z = MathHelper.floor(position.z) - (face == EnumFacing.SOUTH ? 1 : 0);
            current.setPos(x, y, z);

            if (predicate.test(current)) {
                return new PredicateTraceResult(current.toImmutable(), face);
            }
        }

        return new PredicateTraceResult();
    }

    private static boolean isNaN(Vec3d vec) {
        return Double.isNaN(vec.x) || Double.isNaN(vec.y) || Double.isNaN(vec.z);
    }

    /** Which block the ray stopped in and which of its faces it came through. */
    public static final class PredicateTraceResult {

        private final @Nullable BlockPos pos;
        private final @Nullable EnumFacing facing;

        private PredicateTraceResult(BlockPos pos, EnumFacing facing) {
            this.pos = pos;
            this.facing = facing;
        }

        private PredicateTraceResult() {
            this.pos = null;
            this.facing = null;
        }

        public @Nullable EnumFacing getFacing() {
            return this.facing;
        }

        public @Nullable BlockPos getPos() {
            return this.pos;
        }

        public boolean missed() {
            return this.pos == null;
        }
    }
}

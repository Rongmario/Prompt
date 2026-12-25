/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * What a cart's rail is doing under it. Mirrors Create's {@code MinecartSim2020}.
 */
public final class MinecartSim {

    /** The two block offsets a rail shape runs between, as vanilla's own rail matrix has them. */
    private static final Map<BlockRailBase.EnumRailDirection, Vec3i[]> ENDS = ends();

    private MinecartSim() {}

    /** Which way the rail runs, as a unit vector. Vertical for anything that is not a rail. */
    public static Vec3d getRailVec(BlockRailBase.EnumRailDirection shape) {
        return switch (shape) {
            case ASCENDING_NORTH, ASCENDING_SOUTH, NORTH_SOUTH -> new Vec3d(0, 0, 1);
            case ASCENDING_EAST, ASCENDING_WEST, EAST_WEST -> new Vec3d(1, 0, 0);
            case NORTH_EAST, SOUTH_WEST -> new Vec3d(1, 0, 1).normalize();
            case NORTH_WEST, SOUTH_EAST -> new Vec3d(1, 0, -1).normalize();
        };
    }

    /** Where the cart will be next tick, which is what a coupling corrects against. */
    public static Vec3d predictNextPositionOf(EntityMinecart cart) {
        Vec3d motion = VecHelper.clamp(new Vec3d(cart.motionX, cart.motionY, cart.motionZ), 1.0D);
        return new Vec3d(cart.posX, cart.posY, cart.posZ).add(motion);
    }

    /**
     * Whether a coupling may push this cart at all. A furnace cart under its own power and a cart
     * being held still both refuse, so a coupling cannot drag them.
     */
    public static boolean canAddMotion(EntityMinecart cart) {
        if (cart instanceof EntityMinecartFurnace furnace) {
            return MathHelper.epsilonEquals((float) furnace.pushX, 0)
                && MathHelper.epsilonEquals((float) furnace.pushZ, 0);
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(cart);
        return controller == null || !controller.isPresent() || !controller.isStalled();
    }

    /**
     * Moves a cart along its rail by a forced amount, the way vanilla moves it under its own
     * motion.
     *
     * <p>Lifted from vanilla's own rail stepping, because a coupling has to displace a cart
     * without changing the motion it keeps. The motion is restored at the end for that reason: the
     * correction is a position fix, not a push.
     */
    public static void moveCartAlongTrack(EntityMinecart cart, Vec3d forcedMovement,
                                          BlockPos cartPos, IBlockState trackState) {
        if (forcedMovement.equals(Vec3d.ZERO)) {
            return;
        }

        Vec3d previousMotion = new Vec3d(cart.motionX, cart.motionY, cart.motionZ);
        cart.fallDistance = 0.0F;

        double actualX = cart.posX;
        double actualZ = cart.posZ;
        Vec3d actualVec = cart.getPos(cart.posX, cart.posY, cart.posZ);
        double actualY = cartPos.getY() + 1;

        BlockRailBase rail = (BlockRailBase) trackState.getBlock();
        BlockRailBase.EnumRailDirection shape =
            rail.getRailDirection(cart.world, cartPos, trackState, cart);

        switch (shape) {
            case ASCENDING_EAST -> {
                forcedMovement = forcedMovement.add(-cart.getSlopeAdjustment(), 0, 0);
                actualY++;
            }
            case ASCENDING_WEST -> {
                forcedMovement = forcedMovement.add(cart.getSlopeAdjustment(), 0, 0);
                actualY++;
            }
            case ASCENDING_NORTH -> {
                forcedMovement = forcedMovement.add(0, 0, cart.getSlopeAdjustment());
                actualY++;
            }
            case ASCENDING_SOUTH -> {
                forcedMovement = forcedMovement.add(0, 0, -cart.getSlopeAdjustment());
                actualY++;
            }
            default -> { }
        }

        Vec3i[] ends = ENDS.get(shape);
        Vec3i first = ends[0];
        Vec3i second = ends[1];

        // Which end of the rail the movement points at, so the cart is projected the right way.
        if (forcedMovement.x * (second.getX() - first.getX())
            + forcedMovement.z * (second.getZ() - first.getZ()) < 0) {
            Vec3i swap = first;
            first = second;
            second = swap;
        }

        double firstX = cartPos.getX() + 0.5D + first.getX() * 0.5D;
        double firstZ = cartPos.getZ() + 0.5D + first.getZ() * 0.5D;
        double runX = cartPos.getX() + 0.5D + second.getX() * 0.5D - firstX;
        double runZ = cartPos.getZ() + 0.5D + second.getZ() * 0.5D - firstZ;

        double along;
        if (runX == 0.0D) {
            along = actualZ - cartPos.getZ();
        } else if (runZ == 0.0D) {
            along = actualX - cartPos.getX();
        } else {
            along = ((actualX - firstX) * runX + (actualZ - firstZ) * runZ) * 2.0D;
        }

        cart.setPosition(firstX + runX * along, actualY, firstZ + runZ * along);
        cart.motionX = forcedMovement.x;
        cart.motionY = forcedMovement.y;
        cart.motionZ = forcedMovement.z;
        cart.moveMinecartOnRail(cartPos);

        // A rail that ascends out of this block drops the cart onto the next one.
        if (first.getY() != 0 && MathHelper.floor(cart.posX) - cartPos.getX() == first.getX()
            && MathHelper.floor(cart.posZ) - cartPos.getZ() == first.getZ()) {
            cart.setPosition(cart.posX, cart.posY + first.getY(), cart.posZ);
        } else if (second.getY() != 0
            && MathHelper.floor(cart.posX) - cartPos.getX() == second.getX()
            && MathHelper.floor(cart.posZ) - cartPos.getZ() == second.getZ()) {
            cart.setPosition(cart.posX, cart.posY + second.getY(), cart.posZ);
        }

        Vec3d railVec = cart.getPos(cart.posX, cart.posY, cart.posZ);
        if (railVec != null && actualVec != null) {
            double climb = (actualVec.y - railVec.y) * 0.05D;
            double horizontal = Math.sqrt(cart.motionX * cart.motionX + cart.motionZ * cart.motionZ);
            if (horizontal > 0.0D) {
                double scale = (horizontal + climb) / horizontal;
                cart.motionX *= scale;
                cart.motionZ *= scale;
            }
            cart.setPosition(cart.posX, railVec.y, cart.posZ);
        }

        int blockX = MathHelper.floor(cart.posX);
        int blockZ = MathHelper.floor(cart.posZ);
        if (blockX != cartPos.getX() || blockZ != cartPos.getZ()) {
            double horizontal = Math.sqrt(cart.motionX * cart.motionX + cart.motionZ * cart.motionZ);
            cart.motionX = horizontal * (blockX - cartPos.getX());
            cart.motionZ = horizontal * (blockZ - cartPos.getZ());
        }

        cart.motionX = previousMotion.x;
        cart.motionY = previousMotion.y;
        cart.motionZ = previousMotion.z;
    }

    /**
     * The rail the cart is riding. Vanilla works this out the same way but keeps it private, and a
     * cart on a slope reads one block above the rail it is actually on.
     */
    public static BlockPos getCurrentRailPos(EntityMinecart cart) {
        int x = MathHelper.floor(cart.posX);
        int y = MathHelper.floor(cart.posY);
        int z = MathHelper.floor(cart.posZ);
        if (BlockRailBase.isRailBlock(cart.world, new BlockPos(x, y - 1, z))) {
            y--;
        }
        return new BlockPos(x, y, z);
    }

    private static Map<BlockRailBase.EnumRailDirection, Vec3i[]> ends() {
        Vec3i west = EnumFacing.WEST.getDirectionVec();
        Vec3i east = EnumFacing.EAST.getDirectionVec();
        Vec3i north = EnumFacing.NORTH.getDirectionVec();
        Vec3i south = EnumFacing.SOUTH.getDirectionVec();

        Map<BlockRailBase.EnumRailDirection, Vec3i[]> ends =
            new EnumMap<>(BlockRailBase.EnumRailDirection.class);
        ends.put(BlockRailBase.EnumRailDirection.NORTH_SOUTH, new Vec3i[] { north, south });
        ends.put(BlockRailBase.EnumRailDirection.EAST_WEST, new Vec3i[] { west, east });
        ends.put(BlockRailBase.EnumRailDirection.ASCENDING_EAST,
            new Vec3i[] { below(west), east });
        ends.put(BlockRailBase.EnumRailDirection.ASCENDING_WEST,
            new Vec3i[] { west, below(east) });
        ends.put(BlockRailBase.EnumRailDirection.ASCENDING_NORTH,
            new Vec3i[] { north, below(south) });
        ends.put(BlockRailBase.EnumRailDirection.ASCENDING_SOUTH,
            new Vec3i[] { below(north), south });
        ends.put(BlockRailBase.EnumRailDirection.SOUTH_EAST, new Vec3i[] { south, east });
        ends.put(BlockRailBase.EnumRailDirection.SOUTH_WEST, new Vec3i[] { south, west });
        ends.put(BlockRailBase.EnumRailDirection.NORTH_WEST, new Vec3i[] { north, west });
        ends.put(BlockRailBase.EnumRailDirection.NORTH_EAST, new Vec3i[] { north, east });
        return ends;
    }

    private static Vec3i below(Vec3i vec) {
        return new Vec3i(vec.getX(), vec.getY() - 1, vec.getZ());
    }
}

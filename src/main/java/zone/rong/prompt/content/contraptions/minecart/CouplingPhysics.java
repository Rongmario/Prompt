/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart;

import javax.annotation.Nullable;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Keeps two coupled carts the right distance apart.
 *
 * <p>Two passes, because one is not enough. The soft pass adds to the carts' motion so a coupling
 * under tension pulls rather than snaps, and runs on both sides so the drawn position matches. The
 * hard pass then displaces whatever the soft pass could not fix, and is server only because it
 * moves carts outright.
 *
 * <p>A correction is followed along the rail rather than straight at the other cart, or a coupling
 * round a corner would pull its cart off the track.
 */
public final class CouplingPhysics {

    /** How much a single hard correction may move a cart, so a long gap closes over several. */
    private static final float MAX_RESOLVE_SPEED = 1.75F;

    private CouplingPhysics() {}

    public static void tick(World world) {
        for (MinecartController[] coupling : CouplingHandler.loadedCouplings(world)) {
            tickCoupling(world, coupling);
        }
    }

    private static void tickCoupling(World world, MinecartController[] coupling) {
        EntityMinecart first = coupling[0].cart();
        EntityMinecart second = coupling[1].cart();
        if (first == null || second == null) {
            return;
        }

        float length = coupling[0].getCouplingLength(true);
        softCollisionStep(world, first, second, length);
        if (!world.isRemote) {
            hardCollisionStep(world, first, second, length);
        }
    }

    /** Adds to each cart's motion, so next tick's distance is already close to right. */
    public static void softCollisionStep(World world, EntityMinecart first, EntityMinecart second,
                                         double couplingLength) {
        EntityMinecart[] carts = { first, second };
        Vec3d[] nextPositions = {
            MinecartSim.predictNextPositionOf(first), MinecartSim.predictNextPositionOf(second)
        };
        boolean[] canAddMotion = {
            MinecartSim.canAddMotion(first), MinecartSim.canAddMotion(second)
        };

        double futureStress =
            couplingLength - nextPositions[0].distanceTo(nextPositions[1]);
        if (MathHelper.epsilonEquals((float) futureStress, 0)) {
            return;
        }

        // Carts never move more than a block a tick, so the predicted position is reliable.
        Vec3d[] motions = {
            VecHelper.clamp(new Vec3d(first.motionX, first.motionY, first.motionZ), 1.0D),
            VecHelper.clamp(new Vec3d(second.motionX, second.motionY, second.motionZ), 1.0D)
        };

        for (int index = 0; index < 2; index++) {
            int other = 1 - index;
            if (!canAddMotion[index]) {
                continue;
            }

            // A cart that cannot be pushed leaves its whole share of the correction to the other.
            double magnitude = -futureStress / 2.0D;
            if (canAddMotion[index] != canAddMotion[other]) {
                magnitude *= 2.0D;
            }

            Vec3d pos = nextPositions[index];
            Vec3d link = nextPositions[other].subtract(pos);
            BlockRailBase.EnumRailDirection shape = railShapeAt(world, carts[index], pos);

            Vec3d correction = shape != null
                ? followLinkOnRail(link, pos, magnitude, MinecartSim.getRailVec(shape))
                    .subtract(pos)
                : link.normalize().scale(magnitude);

            motions[index] = motions[index]
                .add(VecHelper.clamp(correction, carts[index].getMaxCartSpeedOnRail()));
        }

        for (int index = 0; index < 2; index++) {
            Vec3d motion = VecHelper.clamp(motions[index], carts[index].getMaxCartSpeedOnRail());
            carts[index].motionX = motion.x;
            carts[index].motionY = motion.y;
            carts[index].motionZ = motion.z;
        }
    }

    /**
     * Moves the carts outright to close whatever the soft pass left. Three passes over the pair,
     * because correcting one cart changes what the other one needs.
     */
    public static void hardCollisionStep(World world, EntityMinecart first, EntityMinecart second,
                                         double couplingLength) {
        // The cart that can be pushed goes first, so a correction is not wasted on a held one.
        EntityMinecart[] carts = !MinecartSim.canAddMotion(second)
            && MinecartSim.canAddMotion(first)
            ? new EntityMinecart[] { second, first } : new EntityMinecart[] { first, second };

        boolean firstLoop = true;
        for (int step : new int[] { 0, 1, 0 }) {
            EntityMinecart cart = carts[step];
            EntityMinecart otherCart = carts[1 - step];

            double stress = couplingLength - cart.getDistance(otherCart);
            if (Math.abs(stress) < 1 / 8.0D) {
                continue;
            }

            BlockPos railPos = MinecartSim.getCurrentRailPos(cart);
            IBlockState railState = world.getBlockState(railPos);
            BlockRailBase.EnumRailDirection shape = railState.getBlock() instanceof BlockRailBase rail
                ? rail.getRailDirection(world, railPos, railState, cart) : null;

            Vec3d pos = new Vec3d(cart.posX, cart.posY, cart.posZ);
            Vec3d link = new Vec3d(otherCart.posX, otherCart.posY, otherCart.posZ).subtract(pos);

            // The first pass splits the correction between the pair, later ones apply all of it.
            double magnitude = firstLoop ? -stress / 2.0D : -stress;
            if (!MinecartSim.canAddMotion(cart)) {
                magnitude /= 2.0D;
            }

            Vec3d correction = shape != null
                ? followLinkOnRail(link, pos, magnitude, MinecartSim.getRailVec(shape))
                    .subtract(pos)
                : link.normalize().scale(magnitude);
            correction = VecHelper.clamp(correction,
                Math.min(MAX_RESOLVE_SPEED, cart.getMaxCartSpeedOnRail()));

            if (shape != null) {
                MinecartSim.moveCartAlongTrack(cart, correction, railPos, railState);
            } else {
                cart.move(MoverType.SELF, correction.x, correction.y, correction.z);
                cart.motionX *= 0.95D;
                cart.motionY *= 0.95D;
                cart.motionZ *= 0.95D;
            }
            firstLoop = false;
        }
    }

    /**
     * Where along the rail the cart has to be for the link to the other cart to be the right
     * length. Null means the rail cannot satisfy that at all, and the link is projected onto it
     * instead so the cart at least moves the right way.
     */
    public static Vec3d followLinkOnRail(Vec3d link, Vec3d cart, double diffToReduce,
                                         Vec3d railAxis) {
        double dotProduct = railAxis.dotProduct(link);
        if (Double.isNaN(dotProduct) || dotProduct == 0 || diffToReduce == 0) {
            return cart;
        }

        Vec3d axis = railAxis.scale(-Math.signum(dotProduct));
        Vec3d center = cart.add(link);
        double radius = link.length() - diffToReduce;
        Vec3d intersection = VecHelper.intersectSphere(cart, axis, center, radius);
        return intersection == null ? cart.add(VecHelper.project(link, axis)) : intersection;
    }

    private static @Nullable BlockRailBase.EnumRailDirection railShapeAt(World world,
                                                                         EntityMinecart cart,
                                                                         Vec3d pos) {
        int x = MathHelper.floor(pos.x);
        int y = MathHelper.floor(pos.y);
        int z = MathHelper.floor(pos.z);
        BlockPos railPos = new BlockPos(x, y, z);
        if (!BlockRailBase.isRailBlock(world, railPos)) {
            railPos = railPos.down();
        }
        IBlockState railState = world.getBlockState(railPos);
        return railState.getBlock() instanceof BlockRailBase rail
            ? rail.getRailDirection(world, railPos, railState, cart) : null;
    }
}

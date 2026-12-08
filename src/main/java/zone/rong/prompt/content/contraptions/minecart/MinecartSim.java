/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.minecart;

import net.minecraft.block.BlockRailBase;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * What a cart's rail is doing under it. Mirrors Create's {@code MinecartSim2020}.
 */
public final class MinecartSim {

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
}

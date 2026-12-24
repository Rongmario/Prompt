/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.harvester;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockReed;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Which blocks a harvester cuts and what it leaves behind.
 *
 * <p>Split out of Create's {@code HarvesterMovementBehaviour}, whose other half is the contraption
 * plumbing that decides when a moving actor visits a position.
 */
public final class HarvesterLogic {

    /** Create's config defaults: the harvester replants and does not cut unripe crops. */
    public static final boolean REPLANTS = true;
    public static final boolean HARVEST_PARTIALLY_GROWN = false;

    private HarvesterLogic() {}

    public static boolean isHarvestable(World world, BlockPos pos, IBlockState state) {
        // Fire has an age and no collision, so it would pass for a crop.
        return !(state.getBlock() instanceof BlockFire)
            && (isValidCrop(world, pos, state) || isValidOther(world, pos, state));
    }

    public static boolean isValidCrop(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() instanceof BlockCrops crops) {
            if (HARVEST_PARTIALLY_GROWN) {
                return state != crops.withAge(0) || !REPLANTS;
            }
            return crops.isMaxAge(state);
        }

        if (!hasNoCollision(world, pos, state) && !(state.getBlock() instanceof BlockCocoa)) {
            return false;
        }

        PropertyInteger age = ageProperty(state);
        if (age == null) {
            return false;
        }
        int value = state.getValue(age);
        if (value == 0 && REPLANTS) {
            return false;
        }
        return HARVEST_PARTIALLY_GROWN || maxOf(age) == value;
    }

    /**
     * Not a crop, but still something a blade cuts: cane, leaves, ripe cocoa, loose plants.
     */
    public static boolean isValidOther(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockCrops) {
            return false;
        }
        if (block instanceof BlockReed) {
            return true;
        }
        if (block instanceof BlockLeaves) {
            return true;
        }
        if (block instanceof BlockCocoa) {
            return state.getValue(BlockCocoa.AGE) == 2;
        }
        if (!hasNoCollision(world, pos, state)) {
            return false;
        }
        // A plant with an age property is a crop's business, handled above.
        return ageProperty(state) == null && block instanceof BlockBush;
    }

    /**
     * What replaces the block once it is cut. Air unless the plant regrows from a stub.
     */
    public static IBlockState cutCrop(World world, BlockPos pos, IBlockState state) {
        if (!REPLANTS) {
            return Blocks.AIR.getDefaultState();
        }

        Block block = state.getBlock();
        if (block instanceof BlockCrops crops) {
            return crops.withAge(0);
        }
        if (block instanceof BlockReed) {
            return Blocks.AIR.getDefaultState();
        }
        if (hasNoCollision(world, pos, state) || block instanceof BlockCocoa) {
            PropertyInteger age = ageProperty(state);
            if (age != null) {
                return state.withProperty(age, 0);
            }
        }
        return Blocks.AIR.getDefaultState();
    }

    /**
     * How often cutting the block shows its break effect. Leaves come in bulk, so most of theirs
     * are skipped.
     */
    public static float effectChance(IBlockState state) {
        return state.getBlock() instanceof BlockLeaves ? 0.45F : 1.0F;
    }

    private static boolean hasNoCollision(World world, BlockPos pos, IBlockState state) {
        return state.getCollisionBoundingBox(world, pos) == null;
    }

    private static PropertyInteger ageProperty(IBlockState state) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property instanceof PropertyInteger integer && "age".equals(property.getName())) {
                return integer;
            }
        }
        return null;
    }

    private static int maxOf(PropertyInteger property) {
        int max = 0;
        for (int value : property.getAllowedValues()) {
            max = Math.max(max, value);
        }
        return max;
    }
}

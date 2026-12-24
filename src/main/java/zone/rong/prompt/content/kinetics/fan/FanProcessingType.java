/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.fan;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.damageTypes.CreateDamageSources;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * What a block in the air current does to the items blown through it.
 *
 * <p>Create has four types. Smoking needs a campfire and haunting needs soul fire, neither of
 * which exists in 1.12.2, so only blasting and splashing are here. See
 * {@code docs/divergences.md}.
 */
public enum FanProcessingType {

    /** Fire, lava, magma or a fed blaze burner in the current. Runs the furnace's own recipes. */
    BLASTING(EnumParticleTypes.FLAME) {

        @Override
        public boolean isValidAt(World world, BlockPos pos) {
            IBlockState state = world.getBlockState(pos);
            net.minecraft.block.Block block = state.getBlock();
            if (block instanceof BlazeBurnerBlock) {
                return state.getValue(BlazeBurnerBlock.HEAT_LEVEL).isAtLeast(HeatLevel.FADING);
            }
            return block == Blocks.LAVA || block == Blocks.FLOWING_LAVA || block == Blocks.FIRE
                || block == Blocks.MAGMA;
        }

        @Override
        public @Nullable List<ItemStack> process(ItemStack stack, World world) {
            ItemStack result = FurnaceRecipes.instance().getSmeltingResult(stack);
            return result.isEmpty() ? null : ItemHelper.multipliedOutput(stack, result);
        }

        @Override
        public void affectEntity(Entity entity, World world) {
            if (world.isRemote || entity.isImmuneToFire()) {
                return;
            }
            entity.setFire(10);
            entity.attackEntityFrom(CreateDamageSources.FAN_LAVA, 4.0F);
        }
    },

    /** Water below the current. Washes items, and puts out anything burning. */
    SPLASHING(EnumParticleTypes.WATER_SPLASH) {

        @Override
        public boolean isValidAt(World world, BlockPos pos) {
            net.minecraft.block.Block block = world.getBlockState(pos).getBlock();
            return block == Blocks.WATER || block == Blocks.FLOWING_WATER;
        }

        @Override
        public @Nullable List<ItemStack> process(ItemStack stack, World world) {
            ProcessingRecipe recipe = ProcessingRecipes.SPLASHING.find(stack);
            if (recipe == null) {
                return null;
            }
            List<ItemStack> results = new ArrayList<>();
            for (int roll = 0; roll < stack.getCount(); roll++) {
                recipe.rollResults(world.rand).forEach(rolled -> ItemHelper.addToList(rolled, results));
            }
            return results;
        }

        @Override
        public void affectEntity(Entity entity, World world) {
            if (world.isRemote) {
                return;
            }
            if (entity instanceof EntityEnderman || entity instanceof EntitySnowman
                || entity instanceof EntityBlaze) {
                entity.attackEntityFrom(DamageSource.DROWN, 2.0F);
            }
            if (entity.isBurning()) {
                entity.extinguish();
                world.playSound(null, entity.getPosition(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.NEUTRAL, 0.7F,
                    1.6F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.4F);
            }
        }
    };

    /** How long an item takes to be processed, before the stack size modifier. */
    public static final int PROCESSING_TIME = 300;

    private final EnumParticleTypes particle;

    FanProcessingType(EnumParticleTypes particle) {
        this.particle = particle;
    }

    public abstract boolean isValidAt(World world, BlockPos pos);

    /** What the whole stack turns into, or null where nothing happens to it. */
    public abstract @Nullable List<ItemStack> process(ItemStack stack, World world);

    public abstract void affectEntity(Entity entity, World world);

    public boolean canProcess(ItemStack stack, World world) {
        return this.process(stack, world) != null;
    }

    public EnumParticleTypes getParticle() {
        return this.particle;
    }

    /**
     * Blasting wins over splashing where both apply, which is Create's priority order.
     */
    public static @Nullable FanProcessingType getAt(World world, BlockPos pos) {
        for (FanProcessingType type : values()) {
            if (type.isValidAt(world, pos)) {
                return type;
            }
        }
        return null;
    }
}

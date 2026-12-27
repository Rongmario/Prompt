/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.legacy;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.RecipesConfig;

/**
 * Eats the light sources around it one at a time. Enough of them, or a beacon beneath it, turns it
 * to refined radiance. Dropped into the void it comes back as shadow steel.
 */
public class ChromaticCompoundItem extends Item {

    private static final String LIGHT = "CollectingLight";

    private static final int DULL = 0x413C69;

    public ChromaticCompoundItem() {
        this.setMaxStackSize(16);
    }

    public static int getLight(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? 0 : tag.getInteger(LIGHT);
    }

    private static void setLight(ItemStack stack, int light) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setInteger(LIGHT, light);
        stack.setTagCompound(tag);
    }

    public static int mixColors(int from, int to, float progress) {
        int mixed = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            mixed |= (int) (a + (b - a) * MathHelper.clamp(progress, 0, 1)) << shift;
        }
        return mixed;
    }

    @Override
    public int getItemStackLimit(ItemStack stack) {
        return getLight(stack) > 0 ? 1 : super.getItemStackLimit(stack);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return getLight(stack) > 0;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0D - getLight(stack) / (double) RecipesConfig.LIGHT_SOURCE_COUNT_FOR_REFINED_RADIANCE;
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        return mixColors(DULL, 0xFFFFFF,
            getLight(stack) / (float) RecipesConfig.LIGHT_SOURCE_COUNT_FOR_REFINED_RADIANCE);
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem entity) {
        World world = entity.world;
        ItemStack stack = entity.getItem();
        int needed = RecipesConfig.LIGHT_SOURCE_COUNT_FOR_REFINED_RADIANCE;
        if (world.isRemote) {
            if (world.rand.nextInt(needed + 20) < getLight(stack)) {
                Vec3d at = entity.getPositionVector();
                Vec3d start = VecHelper.offsetRandomly(at, world.rand, 3);
                Vec3d motion = at.subtract(start).normalize().scale(0.2D);
                world.spawnParticle(EnumParticleTypes.END_ROD, start.x, start.y, start.z,
                    motion.x, motion.y, motion.z);
            }
            return false;
        }

        if (entity.posY < -10.0D && RecipesConfig.SHADOW_STEEL_RECIPE) {
            entity.getEntityData().setBoolean("JustCreated", true);
            entity.setItem(new ItemStack(AllItems.SHADOW_STEEL.get(), stack.getCount()));
            return false;
        }
        if (!RecipesConfig.REFINED_RADIANCE_RECIPE) {
            return false;
        }
        if (getLight(stack) >= needed) {
            stack.getTagCompound().removeTag(LIGHT);
            EntityItem radiance = spawnBeside(entity, AllItems.REFINED_RADIANCE.asStack());
            radiance.getEntityData().setBoolean("JustCreated", true);
            stack.shrink(1);
            entity.setItem(stack);
            return false;
        }
        if (isOverBeacon(entity)) {
            entity.getEntityData().setBoolean("JustCreated", true);
            entity.setItem(new ItemStack(AllItems.REFINED_RADIANCE.get(), stack.getCount()));
            return false;
        }
        if (world.rand.nextBoolean()) {
            eatNearbyLight(entity);
        }
        return false;
    }

    private static EntityItem spawnBeside(EntityItem entity, ItemStack stack) {
        EntityItem beside = new EntityItem(entity.world, entity.posX, entity.posY, entity.posZ, stack);
        beside.motionX = entity.motionX;
        beside.motionY = entity.motionY;
        beside.motionZ = entity.motionZ;
        entity.world.spawnEntity(beside);
        return beside;
    }

    private static boolean isOverBeacon(EntityItem entity) {
        World world = entity.world;
        int x = MathHelper.floor(entity.posX);
        int z = MathHelper.floor(entity.posZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x,
            Math.min(MathHelper.floor(entity.posY), world.getHeight(x, z)), z);
        while (pos.getY() > 0) {
            pos.move(EnumFacing.DOWN);
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == Blocks.BEACON) {
                return world.getTileEntity(pos) instanceof TileEntityBeacon beacon && beacon.getField(0) > 0;
            }
            if (state.getLightOpacity(world, pos) >= 255 && state.getBlock() != Blocks.BEDROCK) {
                return false;
            }
        }
        return false;
    }

    /** Looks at one spot nearby, for a light block or a light lying on a belt or depot. */
    private static void eatNearbyLight(EntityItem entity) {
        World world = entity.world;
        BlockPos target = new BlockPos(VecHelper.offsetRandomly(entity.getPositionVector(), world.rand, 3));
        TransportedItemStackHandlerBehaviour held =
            BlockEntityBehaviour.get(world, target, TransportedItemStackHandlerBehaviour.TYPE);
        if (held == null) {
            IBlockState state = world.getBlockState(target);
            if (eat(entity, target, state, state.getLightValue(world, target))) {
                world.destroyBlock(target, false);
            }
            return;
        }
        boolean[] eaten = { false };
        held.handleProcessingOnAllItems(item -> {
            if (eaten[0] || !(item.stack.getItem() instanceof ItemBlock block)) {
                return null;
            }
            IBlockState state = block.getBlock().getStateFromMeta(block.getMetadata(item.stack.getMetadata()));
            if (!eat(entity, target, state, state.getLightValue())) {
                return null;
            }
            eaten[0] = true;
            TransportedItemStack left = item.copy();
            left.stack.shrink(1);
            return new TransportedItemStackHandlerBehaviour.TransportedResult(
                left.stack.isEmpty() ? List.of() : List.of(left), null);
        });
    }

    /** Moves one compound a step on, if the light there is in its sight. */
    private static boolean eat(EntityItem entity, BlockPos target, IBlockState state, int light) {
        World world = entity.world;
        ItemStack stack = entity.getItem();
        if (stack.isEmpty() || light == 0 || state.getBlockHardness(world, target) == -1.0F
            || state.getBlock() == Blocks.BEACON) {
            return false;
        }
        RayTraceResult hit = world.rayTraceBlocks(entity.getPositionVector().add(0, 0.5D, 0),
            VecHelper.getCenterOf(target), false, true, false);
        if (hit != null && !hit.getBlockPos().equals(target)) {
            return false;
        }

        ItemStack lit = stack.splitStack(1);
        setLight(lit, getLight(lit) + 1);
        spawnBeside(entity, lit).setDefaultPickupDelay();
        entity.lifespan = 6000;
        entity.setItem(stack);
        return true;
    }
}

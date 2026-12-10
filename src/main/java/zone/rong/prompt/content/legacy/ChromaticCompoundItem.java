/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.legacy;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;

/**
 * Eats light where it lies. Enough of it and the compound turns to refined radiance; dropped into
 * the void it comes back as shadow steel.
 */
public class ChromaticCompoundItem extends Item {

    /** Create's own figure: ten light sources make one refined radiance. */
    private static final int LIGHT_FOR_RADIANCE = 10;

    private static final String LIGHT = "CollectingLight";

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

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return getLight(stack) > 0;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0D - getLight(stack) / (double) LIGHT_FOR_RADIANCE;
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem entity) {
        World world = entity.world;
        if (world.isRemote) {
            return false;
        }

        ItemStack stack = entity.getItem();
        if (entity.posY < -10.0D) {
            ItemStack steel = new ItemStack(AllItems.SHADOW_STEEL.get(), stack.getCount());
            entity.setItem(steel);
            return false;
        }

        BlockPos pos = entity.getPosition();
        int light = getLight(stack);
        if (world.getLightFromNeighbors(pos) > 11 && entity.ticksExisted % 20 == 0) {
            light++;
            setLight(stack, light);
        }
        if (light >= LIGHT_FOR_RADIANCE) {
            entity.setItem(new ItemStack(AllItems.REFINED_RADIANCE.get(), stack.getCount()));
        }
        return false;
    }
}

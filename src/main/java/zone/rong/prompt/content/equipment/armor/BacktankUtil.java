/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;

/**
 * The air a worn backtank holds, and who is drawing on it.
 */
public final class BacktankUtil {

    private static final String AIR = "Air";

    private BacktankUtil() {}

    public static int getAir(ItemStack backtank) {
        NBTTagCompound tag = backtank.getTagCompound();
        return tag == null ? 0 : Math.min(tag.getInteger(AIR), EquipmentConfig.AIR_IN_BACKTANK);
    }

    public static void setAir(ItemStack backtank, int air) {
        NBTTagCompound tag = backtank.hasTagCompound()
            ? backtank.getTagCompound() : new NBTTagCompound();
        tag.setInteger(AIR, Math.max(0, Math.min(air, EquipmentConfig.AIR_IN_BACKTANK)));
        backtank.setTagCompound(tag);
    }

    public static boolean hasAirRemaining(ItemStack backtank) {
        return getAir(backtank) > 0;
    }

    /** Every tank the entity is wearing that still has air, emptiest first. */
    public static List<ItemStack> getAllWithAir(EntityLivingBase entity) {
        List<ItemStack> tanks = new ArrayList<>();
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack stack = entity.getItemStackFromSlot(slot);
            if (stack.getItem() instanceof BacktankItem && hasAirRemaining(stack)) {
                tanks.add(stack);
            }
        }
        tanks.sort((first, second) -> Integer.compare(getAir(first), getAir(second)));
        return tanks;
    }

    /** Takes air from the emptiest tank first, and says whether there was any to take. */
    public static boolean consumeAir(EntityLivingBase entity, int amount) {
        List<ItemStack> tanks = getAllWithAir(entity);
        if (tanks.isEmpty()) {
            return false;
        }
        ItemStack tank = tanks.get(0);
        setAir(tank, getAir(tank) - amount);
        return true;
    }
}

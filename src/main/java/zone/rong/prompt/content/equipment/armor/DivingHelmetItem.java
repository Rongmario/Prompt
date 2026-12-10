/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.armor;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;

/**
 * Breathes from a worn backtank while the head is under water, and keeps the view clear.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class DivingHelmetItem extends ItemArmor {

    /** One unit of air per this many ticks under water, as Create spends it. */
    private static final int AIR_INTERVAL = 20;

    private final boolean fireResistant;

    public DivingHelmetItem(ArmorMaterial material, boolean fireResistant) {
        super(material, 0, EntityEquipmentSlot.HEAD);
        this.fireResistant = fireResistant;
        this.setMaxStackSize(1);
    }

    public static ItemStack getWornItem(Entity entity) {
        if (!(entity instanceof EntityLivingBase living)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = living.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        return stack.getItem() instanceof DivingHelmetItem ? stack : ItemStack.EMPTY;
    }

    public static boolean isWornBy(Entity entity) {
        return !getWornItem(entity).isEmpty();
    }

    @SubscribeEvent
    public static void breatheUnderwater(LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) {
            return;
        }

        ItemStack helmet = getWornItem(entity);
        if (helmet.isEmpty()) {
            return;
        }

        boolean lava = entity.isInLava();
        if (lava && !((DivingHelmetItem) helmet.getItem()).fireResistant) {
            return;
        }
        if (!entity.isInsideOfMaterial(net.minecraft.block.material.Material.WATER) && !lava) {
            return;
        }

        if (entity.ticksExisted % AIR_INTERVAL == 0 && !BacktankUtil.consumeAir(entity, 1)) {
            return;
        }

        entity.setAir(300);
        if (entity instanceof EntityPlayer) {
            entity.addPotionEffect(new PotionEffect(MobEffects.WATER_BREATHING, 30, 0, true, false));
            entity.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 30, 0, true, false));
            if (lava) {
                entity.addPotionEffect(
                    new PotionEffect(MobEffects.FIRE_RESISTANCE, 30, 0, true, false));
            }
        }
    }
}

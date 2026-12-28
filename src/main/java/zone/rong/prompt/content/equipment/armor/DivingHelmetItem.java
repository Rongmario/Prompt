/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.player.PlayerEvent;
import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.init.MobEffects;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;

/**
 * Breathes from a worn backtank while the head is under water. Netherite helmet, tank and boots
 * together keep fire off for as long as the tank holds air.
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

    /** Refills the breath before the entity's own tick would drown it. */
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
        if (lava ? !isFireResistant(helmet) : canBreathe(entity)) {
            return;
        }

        List<ItemStack> tanks = BacktankUtil.getAllWithAir(entity);
        if (tanks.isEmpty()) {
            return;
        }
        if (lava) {
            if (entity instanceof EntityPlayer player) {
                AllAdvancements.DIVING_SUIT_LAVA.awardTo(player);
            }
            if (!hasFireResistantTank(tanks)) {
                return;
            }
        }

        if (entity.ticksExisted % AIR_INTERVAL == 0) {
            BacktankUtil.consumeAir(entity, 1);
        }
        if (!lava) {
            entity.setAir(300);
            if (entity instanceof EntityPlayer player) {
                AllAdvancements.DIVING_SUIT.awardTo(player);
            }
        }
    }

    private static boolean canBreathe(EntityLivingBase entity) {
        return !entity.isInsideOfMaterial(Material.WATER)
            || entity.canBreatheUnderwater()
            || entity.isPotionActive(MobEffects.WATER_BREATHING)
            || entity instanceof EntityPlayer player && player.capabilities.disableDamage;
    }

    /** The helmet digs as Aqua Affinity does. */
    @SubscribeEvent
    public static void digUnderwater(PlayerEvent.BreakSpeed event) {
        EntityPlayer player = event.getEntityPlayer();
        if (isWornBy(player) && player.isInsideOfMaterial(Material.WATER)
            && !EnchantmentHelper.getAquaAffinityModifier(player)) {
            event.setNewSpeed(event.getNewSpeed() * 5);
        }
    }

    @SubscribeEvent
    public static void resistFire(LivingAttackEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (event.getSource().isFireDamage()
            && isFireResistant(getWornItem(entity))
            && DivingBootsItem.getWornItem(entity).getItem() instanceof DivingBootsItem boots
            && boots.getArmorMaterial() == AllArmorMaterials.NETHERITE
            && hasFireResistantTank(BacktankUtil.getAllWithAir(entity))) {
            event.setCanceled(true);
        }
    }

    public static boolean isFireResistant(ItemStack helmet) {
        return helmet.getItem() instanceof DivingHelmetItem item && item.fireResistant;
    }

    private static boolean hasFireResistantTank(List<ItemStack> tanks) {
        return tanks.stream().anyMatch(tank -> ((BacktankItem) tank.getItem()).isFireResistant());
    }
}

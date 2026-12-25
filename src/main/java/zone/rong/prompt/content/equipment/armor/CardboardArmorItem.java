/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;

/**
 * A box to hide in. Crouch in a full set and mobs lose interest.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class CardboardArmorItem extends ItemArmor {

    public CardboardArmorItem(EntityEquipmentSlot slot) {
        super(AllArmorMaterials.CARDBOARD, 0, slot);
        this.setMaxStackSize(1);
    }

    /** True while a crouching player is wearing the whole set. */
    public static boolean isHiding(Entity entity) {
        if (!(entity instanceof EntityPlayer player) || !player.isSneaking()) {
            return false;
        }
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack worn = player.getItemStackFromSlot(slot);
            if (!(worn.getItem() instanceof CardboardArmorItem)) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void mobsLoseInterest(LivingSetAttackTargetEvent event) {
        EntityLivingBase target = event.getTarget();
        if (target == null || !isHiding(target)) {
            return;
        }
        if (event.getEntityLiving() instanceof EntityLiving mob) {
            mob.setAttackTarget(null);
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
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

    private static final float BOX_HEIGHT = 0.8F;

    public CardboardArmorItem(EntityEquipmentSlot slot) {
        super(AllArmorMaterials.CARDBOARD, 0, slot);
        this.setMaxStackSize(1);
    }

    /** True while a crouching player is wearing the whole set. */
    public static boolean isHiding(Entity entity) {
        if (!(entity instanceof EntityPlayer player) || !player.isSneaking()
            || player.capabilities.isFlying || player.isElytraFlying()) {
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

    /** A mob already after a hidden player gives up within a second. */
    @SubscribeEvent
    public static void mobsForgetTheBox(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityLiving mob) || mob.world.isRemote
            || mob.ticksExisted % 16 != 0) {
            return;
        }
        if (mob.getAttackTarget() != null && isHiding(mob.getAttackTarget())) {
            mob.setAttackTarget(null);
        }
        if (mob.getRevengeTarget() != null && isHiding(mob.getRevengeTarget())) {
            mob.setRevengeTarget(null);
        }
    }

    /** A hidden player is no taller than the box. */
    @SubscribeEvent
    public static void shrinkToTheBox(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (isHiding(player)) {
            AxisAlignedBB box = player.getEntityBoundingBox();
            player.height = BOX_HEIGHT;
            player.setEntityBoundingBox(box.setMaxY(box.minY + BOX_HEIGHT));
            // The game takes 0.08 off a sneaking player's eyes.
            player.eyeHeight = 0.6F + 0.08F;
            if (!player.world.isRemote) {
                AllAdvancements.CARDBOARD_ARMOR.awardTo(player);
            }
        } else if (player.eyeHeight == 0.6F + 0.08F) {
            player.eyeHeight = player.getDefaultEyeHeight();
        }
    }
}

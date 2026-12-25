/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import java.lang.reflect.Field;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.util.Fields;

/**
 * Walks the sea floor. The wearer sinks instead of floating, and jumps off the bottom.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class DivingBootsItem extends ItemArmor {

    private static final Field JUMPING =
        Fields.find(EntityLivingBase.class, "isJumping", "field_70703_bu");

    public DivingBootsItem(ArmorMaterial material) {
        super(material, 0, EntityEquipmentSlot.FEET);
        this.setMaxStackSize(1);
    }

    public static ItemStack getWornItem(Entity entity) {
        if (!(entity instanceof EntityLivingBase living)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = living.getItemStackFromSlot(EntityEquipmentSlot.FEET);
        return stack.getItem() instanceof DivingBootsItem ? stack : ItemStack.EMPTY;
    }

    public static boolean isWornBy(Entity entity) {
        return !getWornItem(entity).isEmpty();
    }

    @SubscribeEvent
    public static void sinkInWater(LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!isWornBy(entity) || !entity.isInWater()) {
            return;
        }

        if (Fields.getBoolean(entity, JUMPING) && entity.onGround) {
            entity.motionY += 0.5D;
            entity.onGround = false;
            return;
        }

        entity.motionY -= 0.05D;
        double speed = Math.sqrt(entity.motionX * entity.motionX + entity.motionZ * entity.motionZ);
        if (speed < 0.145D && !entity.isSneaking()
            && (entity.moveForward != 0.0F || entity.moveStrafing != 0.0F)) {
            entity.motionX *= 1.3D;
            entity.motionZ *= 1.3D;
        }
    }
}

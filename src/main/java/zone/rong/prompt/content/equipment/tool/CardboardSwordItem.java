/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.tool;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;

/** Pretend swordplay. It does no damage and only knocks back, except against arthropods. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class CardboardSwordItem extends ItemSword {

    private static final ToolMaterial CARDBOARD = EnumHelper.addToolMaterial("PROMPT_CARDBOARD",
        0, 59, 2.0F, -1.0F, 5);

    public CardboardSwordItem() {
        super(CARDBOARD);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.type == EnumEnchantmentType.WEAPON
            && enchantment.getName().endsWith("knockback");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void bonk(AttackEntityEvent event) {
        EntityPlayer attacker = event.getEntityPlayer();
        ItemStack stack = attacker.getHeldItemMainhand();
        if (!(stack.getItem() instanceof CardboardSwordItem)
            || !(event.getTarget() instanceof EntityLivingBase target)
            || target.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD) {
            return;
        }
        event.setCanceled(true);
        if (attacker.world.isRemote) {
            return;
        }
        AllSoundEvents.CARDBOARD_SWORD.playOnServer(attacker.world, attacker.getPosition(), 0.75F,
            1.85F);
        float strength = 2 + EnchantmentHelper.getKnockbackModifier(attacker)
            + (attacker.isSprinting() ? 1 : 0);
        float yaw = attacker.rotationYaw * (float) (Math.PI / 180);
        target.dismountRidingEntity();
        target.knockBack(attacker, strength * 0.5F, MathHelper.sin(yaw), -MathHelper.cos(yaw));
        // Sends a struck player their new motion.
        target.velocityChanged = true;
        if (!(target instanceof EntityPlayer) && !(target instanceof IMob)) {
            target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 9, true, false));
        }
        attacker.motionX *= 0.6;
        attacker.motionZ *= 0.6;
        attacker.setSprinting(false);
    }
}

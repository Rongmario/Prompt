/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.extendoGrip;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import zone.rong.prompt.client.AirToolBar;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;
import java.util.UUID;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;

/**
 * Reaches further while held. A grip in each hand reaches further still.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class ExtendoGripItem extends Item {

    public static final int MAX_DAMAGE = 1000;

    private static final AttributeModifier SINGLE_RANGE = new AttributeModifier(
        UUID.fromString("7a1d5d42-9f09-4a1d-8d6c-0f0a2e0c7b11"), "prompt:extendo_grip", 3.0D, 0);

    private static final AttributeModifier DOUBLE_RANGE = new AttributeModifier(
        UUID.fromString("7a1d5d42-9f09-4a1d-8d6c-0f0a2e0c7b12"), "prompt:extendo_grip_dual", 5.0D, 0);

    public ExtendoGripItem() {
        this.setMaxStackSize(1);
        this.setMaxDamage(MAX_DAMAGE);
    }

    public static boolean isHolding(EntityPlayer player) {
        return isGrip(player.getHeldItemMainhand()) || isGrip(player.getHeldItemOffhand());
    }

    private static boolean isGrip(ItemStack stack) {
        return stack.getItem() == AllItems.EXTENDO_GRIP.get();
    }

    /**
     * The modifier follows what is in hand. Both sides run this, since the client measures its own
     * reach and the server checks the one it is told about.
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        EntityPlayer player = event.player;
        boolean dual = isGrip(player.getHeldItemMainhand()) && isGrip(player.getHeldItemOffhand());
        boolean single = !dual && isHolding(player);

        IAttributeInstance reach = player.getAttributeMap()
            .getAttributeInstance(EntityPlayer.REACH_DISTANCE);
        if (!player.world.isRemote) {
            if (single && reach.getModifier(SINGLE_RANGE.getID()) == null) {
                AllAdvancements.EXTENDO_GRIP.awardTo(player);
            }
            if (dual && reach.getModifier(DOUBLE_RANGE.getID()) == null) {
                AllAdvancements.EXTENDO_GRIP_DUAL.awardTo(player);
            }
        }
        apply(reach, SINGLE_RANGE, single);
        apply(reach, DOUBLE_RANGE, dual);
    }

    /** Breaking, placing and hitting each use the grip once. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void useOnBreak(BlockEvent.BreakEvent event) {
        use(event.getPlayer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void useOnPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof EntityPlayer player) {
            use(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void useOnAttack(LivingAttackEvent event) {
        if (event.getSource().getTrueSource() instanceof EntityPlayer player) {
            use(player);
        }
    }

    private static void use(EntityPlayer player) {
        if (player.world.isRemote) {
            return;
        }
        EntityEquipmentSlot slot = isGrip(player.getHeldItemMainhand())
            ? EntityEquipmentSlot.MAINHAND : EntityEquipmentSlot.OFFHAND;
        ItemStack grip = player.getItemStackFromSlot(slot);
        if (isGrip(grip) && !BacktankUtil.canAbsorbDamage(player,
            EquipmentConfig.MAX_EXTENDO_GRIP_ACTIONS)) {
            grip.damageItem(1, player);
        }
    }

    @SubscribeEvent
    public static void knockFurther(LivingKnockBackEvent event) {
        if (event.getAttacker() instanceof EntityPlayer player && isHolding(player)) {
            event.setStrength(event.getStrength() + 2);
        }
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return EquipmentConfig.MAX_EXTENDO_GRIP_ACTIONS > 0 && AirToolBar.isShown(stack);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return AirToolBar.missing(stack);
    }

    private static void apply(IAttributeInstance reach, AttributeModifier modifier, boolean wanted) {
        boolean applied = reach.getModifier(modifier.getID()) != null;
        if (wanted && !applied) {
            reach.applyModifier(modifier);
        } else if (!wanted && applied) {
            reach.removeModifier(modifier);
        }
    }
}

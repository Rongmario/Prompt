/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.extendoGrip;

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
        apply(reach, SINGLE_RANGE, single);
        apply(reach, DOUBLE_RANGE, dual);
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

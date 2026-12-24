/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;

/**
 * Watches what a player with wands in the hotbar builds and breaks, and mirrors it.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class SymmetryHandler {

    /** The wands placing copies right now. Each copy is a placement the other wands still mirror. */
    private static final Set<ItemStack> AT_WORK =
        Collections.newSetFromMap(new IdentityHashMap<>());

    private SymmetryHandler() {}

    /** Runs last, so a placement or a break that something else refuses is not mirrored. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockPlaced(BlockEvent.PlaceEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        boolean paid = !AT_WORK.isEmpty();
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            ItemStack wand = player.inventory.getStackInSlot(slot);
            if (!isEnabledWand(wand) || AT_WORK.contains(wand)) {
                continue;
            }
            if (!paid) {
                payForPlaced(event);
                paid = true;
            }
            AT_WORK.add(wand);
            try {
                SymmetryWandItem.apply(event.getWorld(), wand, player, event.getPos(),
                    event.getPlacedBlock());
            } finally {
                AT_WORK.remove(wand);
            }
        }
    }

    /**
     * Forge shows the held stack here as it was before the placement, and writes its count over
     * that same stack once the event is over. The player gets a new stack that is one short, so
     * what the copies take from it is kept.
     */
    private static void payForPlaced(BlockEvent.PlaceEvent event) {
        EntityPlayer player = event.getPlayer();
        ItemStack held = player.getHeldItem(event.getHand());
        if (player.capabilities.isCreativeMode || !SymmetryWandItem.isRequired(
            SymmetryWandItem.requiredItem(event.getWorld(), event.getPos(), event.getPlacedBlock()),
            held)) {
            return;
        }
        ItemStack left = held.copy();
        left.shrink(1);
        if (event.getHand() == EnumHand.MAIN_HAND) {
            player.inventory.mainInventory.set(player.inventory.currentItem, left);
        } else {
            player.inventory.offHandInventory.set(0, left);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            ItemStack wand = player.inventory.getStackInSlot(slot);
            if (isEnabledWand(wand)) {
                SymmetryWandItem.remove(event.getWorld(), wand, player, event.getPos());
            }
        }
    }

    private static boolean isEnabledWand(ItemStack stack) {
        return stack.getItem() instanceof SymmetryWandItem && SymmetryWandItem.isEnabled(stack);
    }
}

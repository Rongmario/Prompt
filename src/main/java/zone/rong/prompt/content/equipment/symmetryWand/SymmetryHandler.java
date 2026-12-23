/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;

/**
 * Watches what a player with a wand in either hand builds and breaks, and mirrors it.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class SymmetryHandler {

    /** Set while the handler is placing the copies, so they do not mirror each other. */
    private static boolean mirroring;

    private SymmetryHandler() {}

    /** Runs last, so a placement or a break that something else refuses is not mirrored. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockPlaced(BlockEvent.PlaceEvent event) {
        if (mirroring || event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        ItemStack wand = findWand(player);
        if (wand.isEmpty()) {
            return;
        }

        mirroring = true;
        try {
            SymmetryWandItem.apply(event.getWorld(), wand, player, event.getPos(),
                event.getPlacedBlock());
        } finally {
            mirroring = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (mirroring || event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        ItemStack wand = findWand(player);
        if (wand.isEmpty()) {
            return;
        }

        mirroring = true;
        try {
            SymmetryWandItem.remove(event.getWorld(), wand, player, event.getPos());
        } finally {
            mirroring = false;
        }
    }

    private static ItemStack findWand(EntityPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        for (EnumHand hand : EnumHand.values()) {
            ItemStack held = player.getHeldItem(hand);
            if (held.getItem() instanceof SymmetryWandItem && SymmetryWandItem.isEnabled(held)) {
                return held;
            }
        }
        return ItemStack.EMPTY;
    }
}

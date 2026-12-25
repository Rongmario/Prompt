/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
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

    /** Set while a mirrored change is put to other mods, which no wand mirrors again. */
    private static boolean asking;

    private SymmetryHandler() {}

    /**
     * Lets a claim refuse a mirrored break, which Create does not.
     *
     * @return the event that was let through, or null when something refused it
     */
    @Nullable
    static BlockEvent.BreakEvent askToBreak(World world, BlockPos pos, IBlockState state,
                                            EntityPlayer player) {
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(world, pos, state, player);
        return isRefused(() -> MinecraftForge.EVENT_BUS.post(event)) ? null : event;
    }

    /** Puts a creative copy over whatever is there, unless the break or the placement is refused. */
    static boolean placeOver(World world, BlockPos pos, IBlockState copy, EntityPlayer player) {
        if (!world.isAirBlock(pos) && askToBreak(world, pos, world.getBlockState(pos), player) == null) {
            return false;
        }
        BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, pos);
        world.setBlockState(pos, copy, 3);
        if (isRefused(() -> ForgeEventFactory.onPlayerBlockPlace(player, before, EnumFacing.UP,
            EnumHand.MAIN_HAND).isCanceled())) {
            before.restore(true, false);
            return false;
        }
        return true;
    }

    private static boolean isRefused(BooleanSupplier question) {
        boolean before = asking;
        asking = true;
        try {
            return question.getAsBoolean();
        } finally {
            asking = before;
        }
    }

    /** Runs last, so a placement or a break that something else refuses is not mirrored. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockPlaced(BlockEvent.PlaceEvent event) {
        if (event.getWorld().isRemote || asking) {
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
        if (event.getWorld().isRemote || asking) {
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

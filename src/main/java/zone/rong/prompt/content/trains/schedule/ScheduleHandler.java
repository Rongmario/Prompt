/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.schedule;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.Train;

/**
 * Hands a schedule to a train and takes it back.
 *
 * <p>Create does this by giving the schedule to a conductor sitting in the train. Prompt has no
 * seats, so the carriage itself is what gets clicked. See {@code docs/divergences.md}.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ScheduleHandler {

    private ScheduleHandler() {}

    @SubscribeEvent
    public static void onInteractWithCarriage(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof CarriageContraptionEntity carriageEntity)) {
            return;
        }
        if (event.getHand() == EnumHand.OFF_HAND || event.getWorld().isRemote) {
            return;
        }

        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player.isSpectator()) {
            return;
        }
        Train train = carriageEntity.getCarriage() == null
            ? null : carriageEntity.getCarriage().train;
        if (train == null) {
            return;
        }

        ItemStack held = event.getItemStack();

        if (held.getItem() instanceof ScheduleItem) {
            event.setCanceled(true);
            if (train.runtime.getSchedule() != null) {
                say(player, "This train already has a schedule");
                return;
            }
            Schedule schedule = ScheduleItem.getSchedule(held);
            if (schedule == null || schedule.entries.isEmpty()) {
                say(player, "This schedule has no stops");
                return;
            }
            train.runtime.setSchedule(schedule);
            held.shrink(1);
            say(player, "Schedule applied");
            return;
        }

        if (!held.isEmpty()) {
            return;
        }

        event.setCanceled(true);
        if (train.runtime.getSchedule() == null) {
            say(player, "This train has no schedule");
            return;
        }
        if (train.runtime.paused && !train.runtime.completed) {
            train.runtime.paused = false;
            say(player, "Schedule continued");
            return;
        }

        Schedule returned = train.runtime.returnSchedule();
        if (returned != null) {
            ItemStack stack = new ItemStack(AllItems.SCHEDULE.get());
            ScheduleItem.setSchedule(stack, returned);
            player.inventory.placeItemBackInInventory(player.world, stack);
        }
        say(player, "Schedule removed");
    }

    private static void say(EntityPlayer player, String message) {
        player.sendStatusMessage(new TextComponentString(message), false);
    }
}

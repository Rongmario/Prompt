/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.Train;

/**
 * Hands a schedule to a train and takes it back.
 *
 * <p>Create does this by giving the schedule to a conductor sitting in the train. A carriage here
 * carries no riders in its seats, so the carriage itself is what gets clicked. See
 * {@code docs/divergences.md}.
 */
public final class ScheduleHandler {

    private ScheduleHandler() {}

    /**
     * Runs on both sides. The client has no train to ask, so it passes on any click that could
     * mean something to one.
     *
     * @return whether the click was used
     */
    public static boolean interact(EntityPlayer player, EnumHand hand,
                                   CarriageContraptionEntity carriageEntity) {
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty() && !(held.getItem() instanceof ScheduleItem)) {
            return false;
        }
        if (player.world.isRemote) {
            return true;
        }
        if (player.isSpectator() || carriageEntity.getCarriage() == null) {
            return false;
        }

        ScheduleRuntime runtime = carriageEntity.getCarriage().train.runtime;
        return held.isEmpty() ? take(player, runtime) : give(player, held, runtime);
    }

    private static boolean give(EntityPlayer player, ItemStack held, ScheduleRuntime runtime) {
        Schedule schedule = ScheduleItem.getSchedule(held);
        if (schedule == null) {
            return false;
        }
        if (runtime.getSchedule() != null) {
            say(player, "remove_with_empty_hand", TextFormatting.WHITE);
            return true;
        }
        if (schedule.entries.isEmpty()) {
            say(player, "no_stops", TextFormatting.WHITE);
            return true;
        }
        runtime.setSchedule(schedule);
        held.shrink(1);
        say(player, "applied_to_train", TextFormatting.GREEN);
        return true;
    }

    private static boolean take(EntityPlayer player, ScheduleRuntime runtime) {
        if (runtime.getSchedule() == null) {
            return false;
        }
        if (runtime.paused && !runtime.completed) {
            runtime.paused = false;
            say(player, "continued", TextFormatting.WHITE);
            return true;
        }

        ItemStack stack = new ItemStack(AllItems.SCHEDULE.get());
        ScheduleItem.setSchedule(stack, runtime.returnSchedule());
        ItemHandlerHelper.giveItemToPlayer(player, stack);
        say(player, "removed_from_train", TextFormatting.WHITE);
        return true;
    }

    private static void say(EntityPlayer player, String key, TextFormatting color) {
        ITextComponent message = new TextComponentTranslation("prompt.schedule." + key);
        player.sendStatusMessage(message.setStyle(new Style().setColor(color)), true);
    }
}

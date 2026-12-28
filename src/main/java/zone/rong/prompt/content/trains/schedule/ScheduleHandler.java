/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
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
 * Hands a schedule to a train's conductor and takes it back. A conductor is a mob seated at the
 * controls, or a lit blaze burner behind them. An empty hand first resumes a paused schedule.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ScheduleHandler {

    private static final int COOLDOWN = 5;

    private ScheduleHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityLivingBase target)
            || target instanceof EntityPlayer
            || !(target.getRidingEntity() instanceof CarriageContraptionEntity carriageEntity)
            || !(carriageEntity.getContraption() instanceof CarriageContraption contraption)) {
            return;
        }
        ItemStack held = event.getItemStack();
        boolean schedule = held.getItem() instanceof ScheduleItem;
        BlockPos seat = contraption.getSeatOf(target.getUniqueID());
        boolean conducting = seat != null && contraption.getConductorSides(seat) != 0;
        boolean used;
        if (event.getWorld().isRemote) {
            // Only stops the held schedule from opening, the server has the say.
            used = schedule;
        } else {
            used = (schedule || held.isEmpty() && conducting)
                && use(event.getEntityPlayer(), event.getHand(), carriageEntity, conducting);
        }
        if (used) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    /**
     * A click on a carriage's blaze burner. Runs on both sides, and the client has no train to
     * ask, so it passes on any click that could mean something to one.
     *
     * @return whether the click was used
     */
    public static boolean interact(EntityPlayer player, EnumHand hand,
                                   CarriageContraptionEntity carriageEntity, BlockPos localPos) {
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty() && !(held.getItem() instanceof ScheduleItem)
            || !(carriageEntity.getContraption() instanceof CarriageContraption contraption)) {
            return false;
        }
        StructureBlockInfo info = contraption.getBlocks().get(localPos);
        if (info == null || !(info.state().getBlock() instanceof BlazeBurnerBlock)) {
            return false;
        }
        return player.world.isRemote
            || use(player, hand, carriageEntity, contraption.getBlockConductors() != 0);
    }

    private static boolean use(EntityPlayer player, EnumHand hand,
                               CarriageContraptionEntity carriageEntity, boolean conducting) {
        if (player.isSpectator() || carriageEntity.getCarriage() == null
            || player.getCooldownTracker().hasCooldown(AllItems.SCHEDULE.get())) {
            return false;
        }
        ScheduleRuntime runtime = carriageEntity.getCarriage().train.runtime;
        ItemStack held = player.getHeldItem(hand);
        boolean used;
        if (held.isEmpty()) {
            used = take(player, runtime);
        } else if (!conducting) {
            AllSoundEvents.DENY.playOnServer(player.world, player.getPosition());
            say(player, "non_controlling_seat", TextFormatting.RED);
            used = true;
        } else {
            used = give(player, held, runtime);
        }
        // A fake player has no connection to tell about a cooldown.
        if (used && !(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(AllItems.SCHEDULE.get(), COOLDOWN);
        }
        return used;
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
        AllSoundEvents.CONFIRM.playOnServer(player.world, player.getPosition());
        say(player, "applied_to_train", TextFormatting.GREEN);
        AllAdvancements.CONDUCTOR.awardTo(player);
        return true;
    }

    private static boolean take(EntityPlayer player, ScheduleRuntime runtime) {
        if (runtime.getSchedule() == null) {
            return false;
        }
        if (runtime.paused && !runtime.completed) {
            runtime.paused = false;
            AllSoundEvents.CONFIRM.playOnServer(player.world, player.getPosition());
            say(player, "continued", TextFormatting.WHITE);
            return true;
        }

        Schedule returned = runtime.returnSchedule();
        if (returned == null) {
            say(player, "auto_removed_from_train", TextFormatting.WHITE);
            return true;
        }
        ItemStack stack = new ItemStack(AllItems.SCHEDULE.get());
        ScheduleItem.setSchedule(stack, returned);
        ItemHandlerHelper.giveItemToPlayer(player, stack);
        say(player, "removed_from_train", TextFormatting.WHITE);
        return true;
    }

    private static void say(EntityPlayer player, String key, TextFormatting color) {
        ITextComponent message = new TextComponentTranslation("prompt.schedule." + key);
        player.sendStatusMessage(message.setStyle(new Style().setColor(color)), true);
    }
}

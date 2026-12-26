/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import net.minecraft.entity.player.EntityPlayerMP;
import java.util.stream.Collectors;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The schedule, written by clicking rather than typed into a screen.
 *
 * <p>Clicking a station adds it as the next stop, with a short wait. Clicking the air reads the
 * schedule back, and sneaking and clicking the air clears it. Clicking a carriage hands it to that
 * train.
 *
 * <p>Create builds a schedule in a screen, which can express several conditions per stop and
 * instructions other than going somewhere.
 */
public class ScheduleItem extends Item {

    private static final String SCHEDULE_KEY = "Schedule";

    /** How long a train waits at a stop added by clicking. */
    private static final int DEFAULT_WAIT_TICKS = 100;

    public ScheduleItem() {
        this.setMaxStackSize(1);
    }

    public static @Nullable Schedule getSchedule(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(SCHEDULE_KEY)) {
            return null;
        }
        return Schedule.fromTag(tag.getCompoundTag(SCHEDULE_KEY));
    }

    public static void setSchedule(ItemStack stack, @Nullable Schedule schedule) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (schedule == null) {
            tag.removeTag(SCHEDULE_KEY);
        } else {
            tag.setTag(SCHEDULE_KEY, schedule.write());
        }
    }

    public static void addStop(ItemStack stack, String stationName) {
        Schedule schedule = getSchedule(stack);
        if (schedule == null) {
            schedule = new Schedule();
        }
        ScheduleEntry entry = new ScheduleEntry(new DestinationInstruction(stationName));
        entry.add(new ScheduledDelay(DEFAULT_WAIT_TICKS));
        schedule.entries.add(entry);
        setSchedule(stack, schedule);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, held);
        }

        if (player.isSneaking()) {
            setSchedule(held, null);
            PromptLang.translate("schedule.cleared").sendChat(player);
            return new ActionResult<>(EnumActionResult.SUCCESS, held);
        }

        Schedule schedule = getSchedule(held);
        List<String> stations = GlobalRailwayManager.get().getTrackNetworks().stream()
            .flatMap(graph -> graph.getPoints(EdgePointType.STATION).stream())
            .map(station -> station.name)
            .distinct()
            .sorted()
            .collect(Collectors.toList());
        PromptNetwork.sendToClient((EntityPlayerMP) player, new ScheduleScreenPacket(hand,
            schedule == null ? new Schedule() : schedule, stations));
        return new ActionResult<>(EnumActionResult.SUCCESS, held);
    }

    private static List<ITextComponent> describe(Schedule schedule) {
        List<ITextComponent> lines = new java.util.ArrayList<>();
        for (int i = 0; i < schedule.entries.size(); i++) {
            ScheduleEntry entry = schedule.entries.get(i);
            Object target = entry.instruction instanceof DestinationInstruction destination
                ? destination.getFilter()
                : PromptLang.translate("schedule.instruction." + entry.instruction.getId().getPath());
            lines.add(PromptLang.translateDirect("schedule.entry", i + 1, target, entry.conditionCount()));
        }
        return lines;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Schedule schedule = getSchedule(stack);
        if (schedule == null) {
            return;
        }
        describe(schedule).forEach(line -> tooltip.add(line.getUnformattedText()));
    }
}

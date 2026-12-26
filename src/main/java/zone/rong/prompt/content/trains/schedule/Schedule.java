/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import zone.rong.prompt.content.trains.schedule.condition.StationUnloadedCondition;
import zone.rong.prompt.content.trains.schedule.condition.IdleCargoCondition;
import zone.rong.prompt.content.trains.schedule.condition.PlayerPassengerCondition;
import zone.rong.prompt.content.trains.schedule.condition.RedstoneLinkCondition;
import zone.rong.prompt.content.trains.schedule.condition.ItemThresholdCondition;
import zone.rong.prompt.content.trains.schedule.condition.FluidThresholdCondition;
import zone.rong.prompt.content.trains.schedule.condition.TimeOfDayCondition;
import zone.rong.prompt.content.trains.schedule.destination.ChangeThrottleInstruction;
import zone.rong.prompt.content.trains.schedule.destination.ChangeTitleInstruction;
import zone.rong.prompt.content.trains.schedule.destination.FetchPackagesInstruction;
import zone.rong.prompt.content.trains.schedule.destination.DeliverPackagesInstruction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.condition.StationPoweredCondition;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.content.trains.schedule.destination.ScheduleInstruction;

/**
 * A list of stops a train works through.
 *
 * <p>A cyclic schedule starts over at the end, which is the usual case for a line that runs back
 * and forth. One that is not cyclic pauses the train when it runs out.
 */
public class Schedule {

    public static final Map<ResourceLocation, Supplier<? extends ScheduleInstruction>>
        INSTRUCTION_TYPES = new LinkedHashMap<>();
    public static final Map<ResourceLocation, Supplier<? extends ScheduleWaitCondition>>
        CONDITION_TYPES = new LinkedHashMap<>();

    static {
        registerInstruction("destination", DestinationInstruction::new);
        registerInstruction("package_delivery", DeliverPackagesInstruction::new);
        registerInstruction("package_retrieval", FetchPackagesInstruction::new);
        registerInstruction("rename", ChangeTitleInstruction::new);
        registerInstruction("throttle", ChangeThrottleInstruction::new);
        registerCondition("delay", ScheduledDelay::new);
        registerCondition("time_of_day", TimeOfDayCondition::new);
        registerCondition("fluid_threshold", FluidThresholdCondition::new);
        registerCondition("item_threshold", ItemThresholdCondition::new);
        registerCondition("redstone_link", RedstoneLinkCondition::new);
        registerCondition("player_count", PlayerPassengerCondition::new);
        registerCondition("idle", IdleCargoCondition::new);
        registerCondition("unloaded", StationUnloadedCondition::new);
        registerCondition("powered", StationPoweredCondition::new);
    }

    public List<ScheduleEntry> entries = new ArrayList<>();
    public boolean cyclic = true;
    public int savedProgress;

    private static void registerInstruction(String name,
                                            Supplier<? extends ScheduleInstruction> factory) {
        INSTRUCTION_TYPES.put(new ResourceLocation(Prompt.ID, name), factory);
    }

    private static void registerCondition(String name,
                                          Supplier<? extends ScheduleWaitCondition> factory) {
        CONDITION_TYPES.put(new ResourceLocation(Prompt.ID, name), factory);
    }

    /** An unknown id falls back to a destination, so a stale schedule still reads back. */
    public static ScheduleInstruction createInstruction(ResourceLocation id) {
        Supplier<? extends ScheduleInstruction> factory = INSTRUCTION_TYPES.get(id);
        return factory == null ? new DestinationInstruction() : factory.get();
    }

    public static ScheduleWaitCondition createCondition(ResourceLocation id) {
        Supplier<? extends ScheduleWaitCondition> factory = CONDITION_TYPES.get(id);
        return factory == null ? new ScheduledDelay() : factory.get();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (ScheduleEntry entry : this.entries) {
            list.appendTag(entry.write());
        }
        tag.setTag("Entries", list);
        tag.setBoolean("Cyclic", this.cyclic);
        if (this.savedProgress > 0) {
            tag.setInteger("Progress", this.savedProgress);
        }
        return tag;
    }

    public static Schedule fromTag(NBTTagCompound tag) {
        Schedule schedule = new Schedule();
        NBTTagList list = tag.getTagList("Entries", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            schedule.entries.add(ScheduleEntry.fromTag(list.getCompoundTagAt(i)));
        }
        schedule.cyclic = tag.getBoolean("Cyclic");
        schedule.savedProgress = tag.getInteger("Progress");
        return schedule;
    }
}

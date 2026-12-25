/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;
import zone.rong.prompt.content.trains.schedule.destination.ScheduleInstruction;

/**
 * One stop: where to go, and what to wait for once there.
 *
 * <p>Create lets a stop hold several columns of conditions, any one of which releases the train.
 * A schedule here is built by clicking, which can only ever produce one column, so the conditions
 * are a single list and the train waits for each in turn. See {@code docs/divergences.md}.
 */
public class ScheduleEntry {

    public ScheduleInstruction instruction;
    public final List<ScheduleWaitCondition> conditions = new ArrayList<>();

    public ScheduleEntry(ScheduleInstruction instruction) {
        this.instruction = instruction;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Instruction", this.instruction.write());
        if (!this.instruction.supportsConditions()) {
            return tag;
        }
        NBTTagList list = new NBTTagList();
        for (ScheduleWaitCondition condition : this.conditions) {
            list.appendTag(condition.write());
        }
        tag.setTag("Conditions", list);
        return tag;
    }

    public static ScheduleEntry fromTag(NBTTagCompound tag) {
        ScheduleEntry entry =
            new ScheduleEntry(ScheduleInstruction.fromTag(tag.getCompoundTag("Instruction")));
        if (!entry.instruction.supportsConditions()) {
            return entry;
        }
        NBTTagList list = tag.getTagList("Conditions", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            entry.conditions.add(ScheduleWaitCondition.fromTag(list.getCompoundTagAt(i)));
        }
        return entry;
    }
}

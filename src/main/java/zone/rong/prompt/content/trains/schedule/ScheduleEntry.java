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
 * One stop: where to go, and what to wait for once there. The conditions stand in columns. A column
 * is met once each of its conditions has been met in turn, and any one column releases the train.
 */
public class ScheduleEntry {

    public ScheduleInstruction instruction;
    public final List<List<ScheduleWaitCondition>> columns = new ArrayList<>();

    public ScheduleEntry(ScheduleInstruction instruction) {
        this.instruction = instruction;
    }

    /** Adds to the first column. */
    public void add(ScheduleWaitCondition condition) {
        if (this.columns.isEmpty()) {
            this.columns.add(new ArrayList<>());
        }
        this.columns.get(0).add(condition);
    }

    public int conditionCount() {
        return this.columns.stream()
            .mapToInt(List::size)
            .sum();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Instruction", this.instruction.write());
        if (!this.instruction.supportsConditions()) {
            return tag;
        }
        NBTTagList list = new NBTTagList();
        for (List<ScheduleWaitCondition> column : this.columns) {
            NBTTagList conditions = new NBTTagList();
            for (ScheduleWaitCondition condition : column) {
                conditions.appendTag(condition.write());
            }
            list.appendTag(conditions);
        }
        tag.setTag("Conditions", list);
        return tag;
    }

    public static ScheduleEntry fromTag(NBTTagCompound tag) {
        ScheduleEntry entry =
            new ScheduleEntry(ScheduleInstruction.fromTag(tag.getCompoundTag("Instruction")));
        if (!entry.instruction.supportsConditions()
            || !(tag.getTag("Conditions") instanceof NBTTagList list)) {
            return entry;
        }
        // Older schedules hold their one column's conditions directly.
        if (list.getTagType() == 10) {
            for (int i = 0; i < list.tagCount(); i++) {
                entry.add(ScheduleWaitCondition.fromTag(list.getCompoundTagAt(i)));
            }
            return entry;
        }
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagList conditions = (NBTTagList) list.get(i);
            List<ScheduleWaitCondition> column = new ArrayList<>();
            for (int j = 0; j < conditions.tagCount(); j++) {
                column.add(ScheduleWaitCondition.fromTag(conditions.getCompoundTagAt(j)));
            }
            entry.columns.add(column);
        }
        return entry;
    }
}

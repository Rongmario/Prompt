/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.destination;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;

/** One step of a schedule: what the train should do next. */
public abstract class ScheduleInstruction {

    protected NBTTagCompound data = new NBTTagCompound();

    public abstract ResourceLocation getId();

    /** Whether the train waits here afterwards, or moves straight on to the next step. */
    public abstract boolean supportsConditions();

    /** The route this step wants, or null when it cannot be started yet. */
    public abstract @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world);

    public NBTTagCompound getData() {
        return this.data;
    }

    public void setData(NBTTagCompound data) {
        this.data = data;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Id", this.getId().toString());
        tag.setTag("Data", this.data.copy());
        return tag;
    }

    public static ScheduleInstruction fromTag(NBTTagCompound tag) {
        ScheduleInstruction instruction =
            Schedule.createInstruction(new ResourceLocation(tag.getString("Id")));
        instruction.setData(tag.getCompoundTag("Data"));
        return instruction;
    }
}

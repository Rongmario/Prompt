/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.schedule.Schedule;

/**
 * Something a train waits for before it leaves a stop. The context is the condition's own scratch
 * space for that one wait, so a timer can count without the condition itself holding state.
 */
public abstract class ScheduleWaitCondition {

    protected NBTTagCompound data = new NBTTagCompound();

    public abstract ResourceLocation getId();

    public abstract boolean tickCompletion(World world, Train train, NBTTagCompound context);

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

    public static ScheduleWaitCondition fromTag(NBTTagCompound tag) {
        ScheduleWaitCondition condition =
            Schedule.createCondition(new ResourceLocation(tag.getString("Id")));
        condition.setData(tag.getCompoundTag("Data"));
        return condition;
    }

    /** What a display says while the train waits on this. */
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return "";
    }

    /** Whole minutes, or seconds in steps of five, as departure texts count down. */
    protected static String duration(int ticks) {
        boolean minutes = ticks >= 20 * 60;
        int amount = minutes ? ticks / (20 * 60) : (ticks + 99) / 100 * 5;
        return amount + " " + PromptLang.translateDirect("display_text.duration."
            + (minutes ? "minute" : "second") + (amount == 1 ? "" : "s")).getString();
    }
}

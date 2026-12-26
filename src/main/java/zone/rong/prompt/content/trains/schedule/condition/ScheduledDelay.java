/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;

/** Wait a fixed number of ticks. */
public class ScheduledDelay extends ScheduleWaitCondition {

    private static final String TICKS_KEY = "Ticks";

    public ScheduledDelay() {
        this.data.setInteger(TICKS_KEY, 100);
    }

    public ScheduledDelay(int ticks) {
        this.data.setInteger(TICKS_KEY, ticks);
    }

    public int totalWaitTicks() {
        return this.data.getInteger(TICKS_KEY);
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "delay");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        int time = context.getInteger("Time");
        if (time >= this.totalWaitTicks()) {
            return true;
        }
        context.setInteger("Time", time + 1);
        return false;
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return PromptLang.translateDirect("display_text.condition.delay",
            duration(this.totalWaitTicks() - context.getInteger("Time"))).getString();
    }
}

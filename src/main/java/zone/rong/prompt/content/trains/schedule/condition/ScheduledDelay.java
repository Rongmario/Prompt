/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.schedule.condition;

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
        return new ResourceLocation(Prompt.NAMESPACE, "delay");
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
}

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

/** Compares how much of something is aboard against a threshold, once a second. */
public abstract class CargoThresholdCondition extends ScheduleWaitCondition {

    private static final int INTERVAL = 20;

    /** Values of the "Operator" setting. */
    public static final int MORE = 0;
    public static final int LESS = 1;
    public static final int EXACTLY = 2;

    protected CargoThresholdCondition() {
        this.data.setInteger("Threshold", 10);
    }

    /** What is aboard, and what the threshold comes to, both in the same unit. */
    protected abstract long measure(Train train);

    protected long target() {
        return this.data.getInteger("Threshold");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        int time = context.getInteger("Time");
        context.setInteger("Time", (time + 1) % INTERVAL);
        if (time != 0) {
            return false;
        }
        long found = this.measure(train);
        context.setLong("Found", found);
        return switch (this.data.getInteger("Operator")) {
            case LESS -> found < this.target();
            case EXACTLY -> found == this.target();
            default -> found > this.target();
        };
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        if (!context.hasKey("Found")) {
            return "";
        }
        int operator = this.data.getInteger("Operator");
        int shown = this.data.getInteger("Threshold")
            + (operator == LESS ? -1 : operator == MORE ? 1 : 0);
        return PromptLang.translateDirect("display_text.condition.threshold",
            context.getLong("Found") / this.unit(), Math.max(0, shown), this.unitName())
            .getString();
    }

    /** How much of what is measured makes one of what the threshold counts. */
    protected int unit() {
        return 1;
    }

    protected abstract String unitName();
}

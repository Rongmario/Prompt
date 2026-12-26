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

/** Wait for a time of day, repeating as often as the rotation says. */
public class TimeOfDayCondition extends ScheduleWaitCondition {

    /** Ticks between departures, by the "Rotation" setting. */
    private static final int[] ROTATIONS =
        { 24000, 12000, 6000, 4000, 3000, 2000, 1000, 750, 500, 250 };

    /** How long after the time a train may still leave. */
    private static final int WINDOW = 40;

    public TimeOfDayCondition() {
        this.data.setInteger("Hour", 8);
        this.data.setInteger("Rotation", 5);
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "time_of_day");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        int rotation = ROTATIONS[Math.floorMod(this.data.getInteger("Rotation"), ROTATIONS.length)];
        // Day time 0 is six in the morning.
        int target = (int) (((this.data.getInteger("Hour") + 18) % 24 * 1000
            + Math.ceil(this.data.getInteger("Minute") / 60.0D * 1000)) % rotation);
        long past = world.getWorldTime() % rotation - target;
        return past >= 0 && past <= WINDOW;
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        int rotation = ROTATIONS[Math.floorMod(this.data.getInteger("Rotation"), ROTATIONS.length)];
        int target = (int) (((this.data.getInteger("Hour") + 18) % 24 * 1000
            + Math.ceil(this.data.getInteger("Minute") / 60.0D * 1000)) % rotation);
        long wait = Math.floorMod(target - world.getWorldTime(), rotation);
        int departure = (int) ((world.getWorldTime() + wait) % 24000);
        return PromptLang.translateDirect("display_text.condition.time_of_day", String.format(
            "%02d:%02d", (departure / 1000 + 6) % 24, departure % 1000 * 60 / 1000)).getString();
    }
}

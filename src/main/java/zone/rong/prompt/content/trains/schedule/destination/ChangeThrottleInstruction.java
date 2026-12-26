/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.destination;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;

/** Caps the train's speed at a percentage of its top speed from here on. */
public class ChangeThrottleInstruction extends ScheduleInstruction {

    public ChangeThrottleInstruction() {
        this.data.setInteger("Value", 100);
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "throttle");
    }

    @Override
    public boolean supportsConditions() {
        return false;
    }

    @Override
    public @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world) {
        runtime.train.throttle = Math.max(5, Math.min(100, this.data.getInteger("Value"))) / 100.0D;
        runtime.skipEntry();
        return null;
    }
}

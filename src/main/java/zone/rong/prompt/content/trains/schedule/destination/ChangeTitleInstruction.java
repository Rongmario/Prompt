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

/** Sets the title station boards show for the stops that follow. */
public class ChangeTitleInstruction extends ScheduleInstruction {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "rename");
    }

    @Override
    public boolean supportsConditions() {
        return false;
    }

    @Override
    public @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world) {
        runtime.currentTitle = this.data.getString("Text");
        runtime.skipEntry();
        return null;
    }
}

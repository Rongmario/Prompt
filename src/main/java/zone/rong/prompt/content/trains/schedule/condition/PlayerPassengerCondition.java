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

/** Wait for this many players aboard, or at least this many unless "Exact" says otherwise. */
public class PlayerPassengerCondition extends ScheduleWaitCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "player_count");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        int present = train.countPlayerPassengers();
        int target = this.data.getInteger("Count");
        return this.data.getInteger("Exact") != 0 ? present >= target : present == target;
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return PromptLang.translateDirect("display_text.condition.player_count",
            train.countPlayerPassengers(), this.data.getInteger("Count")).getString();
    }
}

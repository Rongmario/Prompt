/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler;
import zone.rong.prompt.content.trains.entity.Train;

/** Wait until a redstone link frequency is powered, or unpowered when "Inverted". */
public class RedstoneLinkCondition extends ScheduleWaitCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "redstone_link");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        boolean powered = RedstoneLinkNetworkHandler.hasAnyLoadedPower(
            new RedstoneLinkNetworkHandler.FrequencyPair(this.frequency("Frequency1"),
                this.frequency("Frequency2")));
        return powered != (this.data.getInteger("Inverted") == 1);
    }

    private RedstoneLinkNetworkHandler.Frequency frequency(String key) {
        return RedstoneLinkNetworkHandler.Frequency.of(
            new ItemStack(this.data.getCompoundTag(key)));
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return PromptLang.translateDirect("display_text.condition.redstone_link").getString();
    }
}

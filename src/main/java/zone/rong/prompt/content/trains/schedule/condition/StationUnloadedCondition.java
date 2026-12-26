/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** Wait until the chunk of the station the train stands at unloads. */
public class StationUnloadedCondition extends ScheduleWaitCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "unloaded");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        GlobalStation station = train.getCurrentStation();
        if (station == null) {
            return false;
        }
        BlockPos pos = station.getBlockEntityPos();
        World stationWorld = DimensionManager.getWorld(station.getBlockEntityDimension());
        return pos != null && (stationWorld == null || !stationWorld.isBlockLoaded(pos));
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return PromptLang.translateDirect("display_text.condition.unloaded").getString();
    }
}

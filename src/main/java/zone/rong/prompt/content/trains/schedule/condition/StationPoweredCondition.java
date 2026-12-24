/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.schedule.condition;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** Wait until the station the train is standing at is powered. */
public class StationPoweredCondition extends ScheduleWaitCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.NAMESPACE, "powered");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        GlobalStation station = train.getCurrentStation();
        if (station == null) {
            return false;
        }
        BlockPos pos = station.getBlockEntityPos();
        World stationWorld = DimensionManager.getWorld(station.getBlockEntityDimension());
        if (pos == null || stationWorld == null || !stationWorld.isBlockLoaded(pos)) {
            return false;
        }
        return stationWorld.isBlockPowered(pos);
    }
}

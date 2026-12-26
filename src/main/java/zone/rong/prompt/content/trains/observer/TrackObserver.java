/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.observer;

import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.signal.SingleBlockEntityEdgePoint;

/**
 * Reports whether a train is passing over one spot of track.
 *
 * <p>The train keeps the observer alive while it is over it, and the count runs down on its own
 * once the train has gone, which is what turns the redstone signal back off.
 *
 * <p>With a filter set it only reports a train carrying a matching item or fluid.
 */
public class TrackObserver extends SingleBlockEntityEdgePoint {

    /** Ticks the observer stays on after a train stops renewing it. */
    private static final int KEEP_ALIVE_TICKS = 8;

    private int activated;
    private @Nullable UUID currentTrain;
    private ItemStack filterItem = ItemStack.EMPTY;
    private FilterItemStack filter = FilterItemStack.EMPTY;

    @Override
    public void tick(TrackGraph graph, boolean preTrains) {
        super.tick(graph, preTrains);
        if (this.activated > 0) {
            this.activated--;
        }
        if (this.activated <= 0) {
            this.currentTrain = null;
        }
    }

    public FilterItemStack getFilter() {
        return this.filter;
    }

    public void setFilter(ItemStack item) {
        if (!ItemStack.areItemStacksEqual(item, this.filterItem)) {
            this.filterItem = item.copy();
            this.filter = FilterItemStack.of(this.filterItem.copy());
        }
    }

    public boolean isActivated() {
        return this.activated > 0;
    }

    public @Nullable UUID getCurrentTrain() {
        return this.currentTrain;
    }

    public void keepAlive(Train train) {
        this.activated = KEEP_ALIVE_TICKS;
        this.currentTrain = train.id;
    }

    @Override
    public void read(NBTTagCompound tag, boolean migration) {
        super.read(tag, migration);
        this.activated = tag.getInteger("Activated");
        this.setFilter(new ItemStack(tag.getCompoundTag("Filter")));
        this.currentTrain = tag.hasUniqueId("TrainId") ? tag.getUniqueId("TrainId") : null;
    }

    @Override
    public void write(NBTTagCompound tag) {
        super.write(tag);
        tag.setInteger("Activated", this.activated);
        tag.setTag("Filter", this.filterItem.writeToNBT(new NBTTagCompound()));
        if (this.currentTrain != null) {
            tag.setUniqueId("TrainId", this.currentTrain);
        }
    }
}

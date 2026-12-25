/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import java.lang.ref.WeakReference;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.signal.SingleBlockEntityEdgePoint;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/**
 * A stop on the network: a name a schedule can ask for, and a note of which train is nearest.
 *
 * <p>The nearest train is a reservation rather than a fact. Whichever train is closest to
 * arriving claims the station, so a second one looking for the same name routes elsewhere instead
 * of queueing up behind it.
 *
 * <p>A station in assembly mode is not a stop at all, because a train is about to be built on top
 * of it, so nothing may approach or pass through.
 */
public class GlobalStation extends SingleBlockEntityEdgePoint {

    public String name = "Track Station";
    public boolean assembling;

    private WeakReference<Train> nearestTrain = new WeakReference<>(null);

    @Override
    public void blockEntityAdded(SmartBlockEntity blockEntity, boolean front) {
        super.blockEntityAdded(blockEntity, front);
        IBlockState state = blockEntity.getBlockState();
        this.assembling = state.getBlock() instanceof StationBlock
            && state.getValue(StationBlock.ASSEMBLING);

        // Track work puts a new point here under the old id, and a train may still be parked at it.
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (this.id.equals(train.currentStation)) {
                this.reserveFor(train);
            }
        }
    }

    public boolean canApproachFrom(TrackNode side) {
        return this.isPrimary(side) && !this.assembling;
    }

    @Override
    public boolean canNavigateVia(TrackNode side) {
        return super.canNavigateVia(side) && !this.assembling;
    }

    public void reserveFor(Train train) {
        Train nearest = this.getNearestTrain();
        if (nearest == null
            || nearest.navigation.distanceToDestination > train.navigation.distanceToDestination) {
            this.nearestTrain = new WeakReference<>(train);
        }
    }

    public void cancelReservation(Train train) {
        if (this.nearestTrain.get() == train) {
            this.nearestTrain = new WeakReference<>(null);
        }
    }

    public void trainDeparted(Train train) {
        this.cancelReservation(train);
    }

    public @Nullable Train getNearestTrain() {
        return this.nearestTrain.get();
    }

    /** The train standing here, as opposed to one on its way. */
    public @Nullable Train getPresentTrain() {
        Train nearest = this.getNearestTrain();
        return nearest == null || nearest.getCurrentStation() != this ? null : nearest;
    }

    /** The train standing here, or the one close enough that it is about to be. */
    public @Nullable Train getImminentTrain() {
        Train nearest = this.getNearestTrain();
        if (nearest == null || nearest.getCurrentStation() == this) {
            return nearest;
        }
        if (!nearest.navigation.isActive() || nearest.navigation.distanceToDestination > 30) {
            return null;
        }
        return nearest;
    }

    @Override
    public void read(NBTTagCompound tag, boolean migration) {
        super.read(tag, migration);
        this.name = tag.getString("Name");
        this.assembling = tag.getBoolean("Assembling");
        this.nearestTrain = new WeakReference<>(null);
    }

    @Override
    public void write(NBTTagCompound tag) {
        super.write(tag);
        tag.setString("Name", this.name);
        tag.setBoolean("Assembling", this.assembling);
    }
}

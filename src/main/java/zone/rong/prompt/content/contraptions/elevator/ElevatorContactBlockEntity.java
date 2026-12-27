/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import zone.rong.prompt.content.decoration.slidingDoor.DoorControlBehaviour;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn.ColumnCoords;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * One elevator contact's own state, and its membership of a column.
 *
 * <p>The column is runtime only, so each contact saves the target floor it last knew about. The
 * first contact to load restores it, which is how a called floor survives a reload.
 */
public class ElevatorContactBlockEntity extends SmartBlockEntity {

    private static final int NO_TARGET = Integer.MIN_VALUE;

    private @Nullable ColumnCoords columnCoords;

    private boolean powered;
    private boolean calling;

    /** Set by the pulley when the platform reaches this floor, read once by the block's tick. */
    private boolean activateBlock;

    private int targetFromNBT = NO_TARGET;

    private String shortName = "";
    private String longName = "";
    private String currentFloor = "";

    private boolean namePending;

    public String getShortName() {
        return this.shortName;
    }

    public String getLongName() {
        return this.longName;
    }

    /** The short name of the floor the platform last reached. */
    public String getCurrentFloor() {
        return this.currentFloor;
    }

    public void updateDisplayedFloor(String floor) {
        if (floor.equals(this.currentFloor)) {
            return;
        }
        this.currentFloor = floor;
        this.markDirty();
        DisplayLinkBlock.notifyGatherers(this.world, this.pos);
    }

    public void updateName(String shortName, String longName) {
        this.shortName = shortName;
        this.longName = longName;
        this.namePending = false;
        this.notifyUpdate();
        ElevatorColumn column = ElevatorColumn.get(this.world, this.columnCoords);
        if (column != null) {
            column.namesChanged();
        }
    }

    public DoorControlBehaviour doorControls;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.doorControls = new DoorControlBehaviour(this));
    }

    public boolean isPowered() {
        return this.powered;
    }

    public void setPowered(boolean powered) {
        this.powered = powered;
        this.notifyUpdate();
    }

    public boolean isCalling() {
        return this.calling;
    }

    public void setCalling(boolean calling) {
        this.calling = calling;
        this.notifyUpdate();
    }

    public void activate() {
        this.activateBlock = true;
        this.markDirty();
    }

    public boolean consumeActivation() {
        boolean activate = this.activateBlock;
        this.activateBlock = false;
        this.markDirty();
        return activate;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (this.world.isRemote) {
            return;
        }

        this.columnCoords = ElevatorContactBlock.getColumnCoords(this.world, this.pos);
        if (this.columnCoords == null) {
            return;
        }
        ElevatorColumn column = ElevatorColumn.getOrCreate(this.world, this.columnCoords);
        column.add(this.pos);
        this.namePending = this.shortName.isBlank();

        if (this.targetFromNBT != NO_TARGET) {
            column.target(this.targetFromNBT);
            this.targetFromNBT = NO_TARGET;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.namePending) {
            return;
        }
        this.namePending = false;
        ElevatorColumn column = ElevatorColumn.get(this.world, this.columnCoords);
        if (column != null) {
            column.initNames();
        }
    }

    @Override
    public void unload() {
        if (this.columnCoords != null) {
            ElevatorColumn column = ElevatorColumn.get(this.world, this.columnCoords);
            if (column != null) {
                column.remove(this.pos);
            }
        }
        super.unload();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Powered", this.powered);
        tag.setBoolean("Calling", this.calling);
        tag.setString("ShortName", this.shortName);
        tag.setString("LongName", this.longName);
        tag.setString("CurrentFloor", this.currentFloor);
        if (clientPacket) {
            return super.write(tag, clientPacket);
        }

        tag.setBoolean("Activate", this.activateBlock);
        if (this.columnCoords != null) {
            ElevatorColumn column = ElevatorColumn.get(this.world, this.columnCoords);
            if (column != null && column.isTargetAvailable()) {
                tag.setInteger("ColumnTarget", column.getTargetedYLevel());
                tag.setBoolean("ColumnActive", column.isActive());
            }
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.powered = tag.getBoolean("Powered");
        this.calling = tag.getBoolean("Calling");
        this.shortName = tag.getString("ShortName");
        this.longName = tag.getString("LongName");
        this.currentFloor = tag.getString("CurrentFloor");
        super.read(tag, clientPacket);

        if (clientPacket) {
            return;
        }
        this.activateBlock = tag.getBoolean("Activate");
        if (!tag.hasKey("ColumnTarget")) {
            return;
        }

        int target = tag.getInteger("ColumnTarget");
        if (this.columnCoords == null) {
            // Read before initialize, so the column does not exist yet to be told.
            this.targetFromNBT = target;
            return;
        }
        ElevatorColumn column = ElevatorColumn.getOrCreate(this.world, this.columnCoords);
        column.target(target);
        column.setActive(tag.getBoolean("ColumnActive"));
    }
}

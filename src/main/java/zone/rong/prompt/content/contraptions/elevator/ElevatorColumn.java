/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * One shaft of elevator contacts, and which floor of it has been called.
 *
 * <p>A column is identified by the two horizontal coordinates its contacts share plus the side they
 * face, so contacts in the same vertical line but facing different ways are separate columns. Only
 * the called floor lives here; the platform itself belongs to the pulley.
 *
 * <p>Runtime state, rebuilt as contacts load. What survives a save is each contact's own copy of
 * the target, which is how the column comes back with a floor already called.
 */
public class ElevatorColumn {

    /** Both sides of a single player game reach this, each through its own world. */
    private static final Map<World, Map<ColumnCoords, ElevatorColumn>> LOADED_COLUMNS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private final World world;
    private final ColumnCoords coords;

    /** Contact heights, ascending, so the floor list reads bottom to top. */
    private final List<Integer> contacts = new ArrayList<>();

    private int targetedYLevel;
    private boolean targetAvailable;
    private boolean active;

    private ElevatorColumn(World world, ColumnCoords coords) {
        this.world = world;
        this.coords = coords;
    }

    public static @Nullable ElevatorColumn get(World world, @Nullable ColumnCoords coords) {
        return coords == null ? null : columns(world).get(coords);
    }

    public static ElevatorColumn getOrCreate(World world, ColumnCoords coords) {
        return columns(world).computeIfAbsent(coords, c -> new ElevatorColumn(world, c));
    }

    private static Map<ColumnCoords, ElevatorColumn> columns(World world) {
        return LOADED_COLUMNS.computeIfAbsent(world, w -> new HashMap<>());
    }

    public Collection<BlockPos> getContacts() {
        List<BlockPos> positions = new ArrayList<>(this.contacts.size());
        for (int y : this.contacts) {
            positions.add(this.contactAt(y));
        }
        return positions;
    }

    public BlockPos contactAt(int y) {
        return new BlockPos(this.coords.x(), y, this.coords.z());
    }

    public void add(BlockPos contactPos) {
        int y = contactPos.getY();
        if (this.contacts.contains(y)) {
            return;
        }
        int index = 0;
        while (index < this.contacts.size() && this.contacts.get(index) < y) {
            index++;
        }
        this.contacts.add(index, y);
    }

    public void remove(BlockPos contactPos) {
        this.contacts.remove((Integer) contactPos.getY());
        this.checkEmpty();
    }

    public void target(int yLevel) {
        this.targetedYLevel = yLevel;
        this.targetAvailable = true;
    }

    public boolean isTargetAvailable() {
        return this.targetAvailable;
    }

    public int getTargetedYLevel() {
        return this.targetedYLevel;
    }

    public void setActive(boolean active) {
        this.active = active;
        this.markDirty();
        this.checkEmpty();
    }

    public boolean isActive() {
        return this.active;
    }

    /** Each contact saves the column's target itself, so they all have to be written again. */
    public void markDirty() {
        for (BlockPos pos : this.getContacts()) {
            TileEntity blockEntity = this.world.getTileEntity(pos);
            if (blockEntity instanceof ElevatorContactBlockEntity contact) {
                contact.markDirty();
            }
        }
    }

    /** Takes every contact in the shaft over to the elevator variant once a platform assembles. */
    public void gatherAll() {
        for (int y = 0; y < this.world.getHeight(); y++) {
            BlockPos pos = this.contactAt(y);
            if (this.coords.equals(ElevatorContactBlock.getColumnCoords(this.world, pos))) {
                ElevatorContactBlock.convertToElevatorContact(this.world, pos);
            }
        }
    }

    private void checkEmpty() {
        if (this.contacts.isEmpty() && !this.active) {
            columns(this.world).remove(this.coords);
        }
    }

    public record ColumnCoords(int x, int z, EnumFacing side) {

        public ColumnCoords relative(BlockPos anchor) {
            return new ColumnCoords(this.x + anchor.getX(), this.z + anchor.getZ(), this.side);
        }

        public NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("X", this.x);
            tag.setInteger("Z", this.z);
            tag.setInteger("Side", this.side.getIndex());
            return tag;
        }

        public static ColumnCoords read(NBTTagCompound tag) {
            return new ColumnCoords(tag.getInteger("X"), tag.getInteger("Z"),
                EnumFacing.byIndex(tag.getInteger("Side")));
        }
    }
}

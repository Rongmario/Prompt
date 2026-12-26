/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;

/** What a port was aimed at when it was placed, kept as an offset from the port. */
public abstract class PackagePortTarget {

    public BlockPos relativePos;

    protected PackagePortTarget(BlockPos relativePos) {
        this.relativePos = relativePos;
    }

    /** Sends a box into the target, or only asks whether it would go. */
    public abstract boolean export(World world, BlockPos portPos, ItemStack box, boolean simulate);

    public abstract void register(PackagePortBlockEntity port);

    public abstract void deregister(PackagePortBlockEntity port);

    public abstract @Nullable Vec3d getExactTargetLocation(World world, BlockPos portPos);

    public abstract NBTTagCompound write();

    public static PackagePortTarget read(NBTTagCompound tag) {
        if (tag.getBoolean("Station")) {
            return new Station(BlockPos.fromLong(tag.getLong("Pos")));
        }
        return new Chain(BlockPos.fromLong(tag.getLong("Pos")), tag.getFloat("ChainPos"),
            BlockPos.fromLong(tag.getLong("Connection")), tag.getBoolean("Flipped"));
    }

    /** The train station a postbox trades through. */
    public static class Station extends PackagePortTarget {

        public Station(BlockPos relativePos) {
            super(relativePos);
        }

        public @Nullable GlobalStation station(World world, BlockPos portPos) {
            BlockPos pos = portPos.add(this.relativePos);
            return world.isBlockLoaded(pos)
                && world.getTileEntity(pos) instanceof StationBlockEntity station
                ? station.getStation() : null;
        }

        /** Trains come to the station, so there is nothing to push at it. */
        @Override
        public boolean export(World world, BlockPos portPos, ItemStack box, boolean simulate) {
            return false;
        }

        @Override
        public void register(PackagePortBlockEntity port) {
            GlobalStation station = this.station(port.getWorld(), port.getPos());
            if (station != null) {
                station.attachPort(port);
            }
        }

        @Override
        public void deregister(PackagePortBlockEntity port) {
            GlobalStation station = this.station(port.getWorld(), port.getPos());
            if (station != null) {
                station.detachPort(port);
            }
        }

        @Override
        public Vec3d getExactTargetLocation(World world, BlockPos portPos) {
            BlockPos pos = portPos.add(this.relativePos);
            return new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        }

        @Override
        public NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("Pos", this.relativePos.toLong());
            tag.setBoolean("Station", true);
            return tag;
        }
    }

    /** A spot on a chain conveyor wheel, or on one of its chains. */
    public static class Chain extends PackagePortTarget {

        public float chainPos;

        /** The chain towards a neighbour, or the origin for the wheel itself. */
        public BlockPos connection;

        public boolean flipped;

        public Chain(BlockPos relativePos, float chainPos, BlockPos connection, boolean flipped) {
            super(relativePos);
            this.chainPos = chainPos;
            this.connection = connection;
            this.flipped = flipped;
        }

        private @Nullable ChainConveyorBlockEntity wheel(World world, BlockPos portPos) {
            BlockPos pos = portPos.add(this.relativePos);
            if (!world.isBlockLoaded(pos)) {
                return null;
            }
            TileEntity entity = world.getTileEntity(pos);
            return entity instanceof ChainConveyorBlockEntity wheel ? wheel : null;
        }

        private boolean onChain() {
            return !BlockPos.ORIGIN.equals(this.connection);
        }

        @Override
        public boolean export(World world, BlockPos portPos, ItemStack box, boolean simulate) {
            ChainConveyorBlockEntity wheel = this.wheel(world, portPos);
            if (wheel == null
                || this.onChain() && !wheel.getConnections().contains(this.connection)) {
                return false;
            }
            if (simulate) {
                return wheel.getSpeed() != 0 && wheel.canAcceptPackagesFor(this.connection);
            }
            return wheel.addPackage(new ChainConveyorPackage(this.chainPos, box.copy()),
                this.connection);
        }

        @Override
        public void register(PackagePortBlockEntity port) {
            World world = port.getWorld();
            ChainConveyorBlockEntity wheel = this.wheel(world, port.getPos());
            if (wheel == null) {
                return;
            }

            // A reversed chain carries boxes on the other strand, so the port moves over to it.
            if (this.onChain() && wheel.getSpeed() != 0 && wheel.getSpeed() < 0 != this.flipped) {
                this.deregister(port);
                ChainConveyorBlockEntity.ConnectionStats stats = wheel.getStats(this.connection);
                BlockPos far = wheel.getPos().add(this.connection);
                if (stats == null
                    || !(world.getTileEntity(far) instanceof ChainConveyorBlockEntity other)) {
                    return;
                }
                this.chainPos = stats.chainLength() - this.chainPos;
                this.connection = BlockPos.ORIGIN.subtract(this.connection);
                this.flipped = !this.flipped;
                this.relativePos = far.subtract(port.getPos());
                wheel = other;
                port.notifyUpdate();
            }

            String filter = port.getFilterString();
            if (filter == null
                || this.onChain() && !wheel.getConnections().contains(this.connection)) {
                return;
            }
            wheel.routingTable.receivePortInfo(filter, this.connection);
            (this.onChain() ? wheel.travelPorts : wheel.loopPorts).put(
                BlockPos.ORIGIN.subtract(this.relativePos),
                new ChainConveyorBlockEntity.ConnectedPort(this.chainPos, this.connection, filter));
        }

        @Override
        public void deregister(PackagePortBlockEntity port) {
            ChainConveyorBlockEntity wheel = this.wheel(port.getWorld(), port.getPos());
            if (wheel == null) {
                return;
            }
            BlockPos offset = BlockPos.ORIGIN.subtract(this.relativePos);
            wheel.loopPorts.remove(offset);
            wheel.travelPorts.remove(offset);
            String filter = port.getFilterString();
            if (filter != null) {
                wheel.routingTable.removePort(filter);
            }
        }

        @Override
        public @Nullable Vec3d getExactTargetLocation(World world, BlockPos portPos) {
            ChainConveyorBlockEntity wheel = this.wheel(world, portPos);
            return wheel == null ? null
                : wheel.getPackagePosition(this.chainPos, this.connection);
        }

        @Override
        public NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("Pos", this.relativePos.toLong());
            tag.setFloat("ChainPos", this.chainPos);
            tag.setLong("Connection", this.connection.toLong());
            tag.setBoolean("Flipped", this.flipped);
            return tag;
        }
    }
}

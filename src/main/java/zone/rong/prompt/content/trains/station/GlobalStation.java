/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.trains.entity.Carriage;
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

    /** The postboxes aimed at this station, by position. */
    private final Map<BlockPos, GlobalPackagePort> ports = new HashMap<>();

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

    /** The package ports linked to this station. */
    public Map<BlockPos, GlobalPackagePort> getPorts() {
        return this.ports;
    }

    public void attachPort(PackagePortBlockEntity blockEntity) {
        GlobalPackagePort port = this.ports.get(blockEntity.getPos());
        if (port == null) {
            port = new GlobalPackagePort();
            this.ports.put(blockEntity.getPos(), port);
            port.save(blockEntity.inventory);
        } else {
            port.restore(blockEntity.inventory);
        }
        port.address = blockEntity.getFilterString();
    }

    public void detachPort(PackagePortBlockEntity blockEntity) {
        GlobalPackagePort port = this.ports.remove(blockEntity.getPos());
        if (port != null) {
            port.restore(blockEntity.inventory);
            GlobalRailwayManager.get().markTracksDirty();
        }
    }

    /** Takes the postbox's new contents into its buffer. */
    public void savePort(PackagePortBlockEntity blockEntity) {
        GlobalPackagePort port = this.ports.get(blockEntity.getPos());
        if (port != null) {
            port.save(blockEntity.inventory);
        }
    }

    /**
     * Trades packages with a train standing here. Every carriage hands the ports what is addressed
     * to them and takes whatever they hold for elsewhere.
     */
    public void runMailTransfer(Train train) {
        if (this.ports.isEmpty()) {
            return;
        }
        World world = DimensionManager.getWorld(this.getBlockEntityDimension());
        for (Carriage carriage : train.carriages) {
            carriage.withCargo(cargo -> this.exchange(world, cargo));
        }
    }

    private void exchange(@Nullable World world, IItemHandlerModifiable cargo) {
        List<Mailbox> mailboxes = new ArrayList<>();
        for (Iterator<Map.Entry<BlockPos, GlobalPackagePort>> entries =
                 this.ports.entrySet().iterator(); entries.hasNext(); ) {
            Map.Entry<BlockPos, GlobalPackagePort> entry = entries.next();
            GlobalPackagePort port = entry.getValue();
            if (world == null || !world.isBlockLoaded(entry.getKey())) {
                mailboxes.add(new Mailbox(port, port.offlineBuffer, null));
            } else if (world.getTileEntity(entry.getKey()) instanceof PostboxBlockEntity box) {
                port.restore(box.inventory);
                mailboxes.add(new Mailbox(port, box.inventory, box));
            } else {
                entries.remove();
            }
        }

        for (Mailbox mailbox : mailboxes) {
            IItemHandlerModifiable inventory = mailbox.inventory;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (PackageItem.isPackage(stack) && !mailbox.port.accepts(stack)
                    && ItemHandlerHelper.insertItemStacked(cargo, stack, false).isEmpty()) {
                    inventory.setStackInSlot(slot, ItemStack.EMPTY);
                    mailbox.changed();
                    mailbox.tell("package_sent", stack);
                }
            }
        }

        for (int slot = 0; slot < cargo.getSlots(); slot++) {
            ItemStack stack = cargo.getStackInSlot(slot);
            if (!PackageItem.isPackage(stack)) {
                continue;
            }
            for (Mailbox mailbox : mailboxes) {
                if (mailbox.port.accepts(stack) && ItemHandlerHelper
                    .insertItemStacked(mailbox.inventory, stack, false).isEmpty()) {
                    cargo.setStackInSlot(slot, ItemStack.EMPTY);
                    mailbox.changed();
                    mailbox.tell("package_received", stack);
                    break;
                }
            }
        }
    }

    private record Mailbox(GlobalPackagePort port, IItemHandlerModifiable inventory,
                           @Nullable PostboxBlockEntity box) {

        void tell(String event, ItemStack box) {
            if (this.box != null) {
                this.box.computer.queue(event, box);
            }
        }

        void changed() {
            if (this.box == null) {
                this.port.primed = true;
            } else {
                // Bone meal sparkles.
                this.box.getWorld().playEvent(2005, this.box.getPos(), 40);
            }
            GlobalRailwayManager.get().markTracksDirty();
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean migration) {
        super.read(tag, migration);
        this.name = tag.getString("Name");
        this.assembling = tag.getBoolean("Assembling");
        this.nearestTrain = new WeakReference<>(null);
        this.ports.clear();
        NBTTagList ports = tag.getTagList("Ports", 10);
        for (int index = 0; index < ports.tagCount(); index++) {
            NBTTagCompound entry = ports.getCompoundTagAt(index);
            this.ports.put(NBTUtil.getPosFromTag(entry.getCompoundTag("Pos")),
                GlobalPackagePort.read(entry));
        }
    }

    @Override
    public void write(NBTTagCompound tag) {
        super.write(tag);
        tag.setString("Name", this.name);
        tag.setBoolean("Assembling", this.assembling);
        NBTTagList ports = new NBTTagList();
        this.ports.forEach((pos, port) -> {
            NBTTagCompound entry = port.write();
            entry.setTag("Pos", NBTUtil.createPosTag(pos));
            ports.appendTag(entry);
        });
        tag.setTag("Ports", ports);
    }
}

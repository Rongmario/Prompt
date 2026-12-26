/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.smartObserver;

import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.PipeConnection;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.utility.BlockFace;

/**
 * What the observer watches. Each tick it tests the block it faces, and then that block's
 * inventory, against the filter, and pulses for a few ticks when either matches.
 */
public class SmartObserverBlockEntity extends SmartBlockEntity {

    private static final int DEFAULT_DELAY = 6;

    private FilteringBehaviour filtering;

    private InvManipulationBehaviour observedInventory;

    private TankManipulationBehaviour observedTank;

    private VersionedInventoryTrackerBehaviour versions;

    /** What the last search of the inventory found, which holds until the inventory changes. */
    private boolean found;

    private int turnOffTicks;

    private boolean powered;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.detector(false))
            .withCallback(stack -> this.versions.reset()));
        behaviours.add(this.observedTank = new TankManipulationBehaviour(this,
            (world, pos, state) -> new BlockFace(pos,
                SmartObserverBlock.getTargetDirection(state))));
        behaviours.add(this.observedInventory = InvManipulationBehaviour.forExtraction(this,
            (world, pos, state) -> new BlockFace(pos,
                SmartObserverBlock.getTargetDirection(state))));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (this.turnOffTicks > 0) {
            this.turnOffTicks--;
            if (this.turnOffTicks == 0) {
                this.world.scheduleUpdate(this.pos, state.getBlock(), 1);
            }
        }

        BlockPos targetPos = this.pos.offset(SmartObserverBlock.getTargetDirection(state));
        IBlockState target = this.world.getBlockState(targetPos);

        if (!this.filtering.isEmpty()) {
            ItemStack asStack = target.getBlock().getItem(this.world, targetPos, target);
            if (asStack.isEmpty()) {
                // A mob spawner names no item of its own, though it has one.
                asStack = new ItemStack(target.getBlock());
            }
            if (!asStack.isEmpty() && this.filtering.test(asStack)) {
                this.activate(3);
                return;
            }
        }

        TransportedItemStackHandlerBehaviour transported =
            BlockEntityBehaviour.get(this.world, targetPos, TransportedItemStackHandlerBehaviour.TYPE);
        if (transported != null) {
            transported.handleProcessingOnAllItems(item -> {
                if (this.filtering.test(item.stack) && this.turnOffTicks != DEFAULT_DELAY) {
                    this.activate(DEFAULT_DELAY);
                }
                return null;
            });
            return;
        }

        FluidTransportBehaviour pipe =
            BlockEntityBehaviour.get(this.world, targetPos, FluidTransportBehaviour.TYPE);
        if (pipe != null) {
            for (EnumFacing side : EnumFacing.VALUES) {
                PipeConnection connection = pipe.getConnection(side);
                PipeConnection.Flow flow = connection == null ? null : connection.getFlow();
                if (flow != null && flow.inbound && flow.complete && this.filtering.test(flow.fluid)) {
                    this.activate(DEFAULT_DELAY);
                    return;
                }
            }
            return;
        }

        if (this.world.getTileEntity(targetPos) instanceof ChainConveyorBlockEntity conveyor) {
            for (ChainConveyorPackage box : conveyor.getLoopingPackages()) {
                if (this.filtering.test(box.item)) {
                    this.activate(DEFAULT_DELAY);
                    return;
                }
            }
            return;
        }

        if (this.observedInventory.hasInventory()) {
            IItemHandler inventory = this.observedInventory.getInventory();
            if (!this.versions.stillWaiting(inventory)) {
                this.versions.awaitNewVersion(inventory);
                this.found = !this.observedInventory.simulate()
                    .extract(ExtractionCountMode.UPTO, 1).isEmpty();
            }
            if (this.found) {
                this.activate(DEFAULT_DELAY);
                return;
            }
        }

        if (this.observedTank.simulate().extractAny() != null) {
            this.activate(DEFAULT_DELAY);
        }
    }

    /** A funnel next to the watched spot moved something. */
    public void onFunnelTransfer(ItemStack transferred) {
        if (this.filtering.test(transferred)) {
            this.activate(4);
        }
    }

    private void activate(int ticks) {
        IBlockState state = this.getBlockState();
        this.turnOffTicks = ticks;
        DisplayLinkBlock.notifyGatherers(this.world, this.pos);
        this.setPowered(true);
    }

    public boolean isPowered() {
        return this.powered;
    }

    void setPowered(boolean powered) {
        if (this.powered == powered) {
            return;
        }
        this.powered = powered;
        this.notifyUpdate();
        this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockState().getBlock(), false);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TurnOffTicks", this.turnOffTicks);
        tag.setBoolean("Powered", this.powered);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.turnOffTicks = tag.getInteger("TurnOffTicks");
        boolean wasPowered = this.powered;
        this.powered = tag.getBoolean("Powered");
        if (clientPacket && wasPowered != this.powered) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }
}

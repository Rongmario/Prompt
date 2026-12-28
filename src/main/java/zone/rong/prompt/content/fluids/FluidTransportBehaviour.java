/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What makes a block part of a pipe run. Each open side holds the pressure pumps put on it and the
 * fluid creeping along it.
 */
public abstract class FluidTransportBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<FluidTransportBehaviour> TYPE = new BehaviourType<>();

    private enum Phase {
        /** Pumps may still be handing out pressure. */
        WAIT_FOR_PUMPS,
        /** No flow is cut until every pipe has had the chance to turn its own around. */
        FLIP_FLOWS,
        IDLE
    }

    protected @Nullable Map<EnumFacing, PipeConnection> interfaces;

    private Phase phase = Phase.WAIT_FOR_PUMPS;

    /** Set when the run has to be laid out again, on the next tick. */
    private boolean runChanged;

    protected FluidTransportBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public abstract boolean canHaveFlowToward(IBlockState state, EnumFacing side);

    public boolean canPullFluidFrom(@Nullable FluidStack fluid, IBlockState state, EnumFacing side) {
        return true;
    }

    @Override
    public void initialize() {
        super.initialize();
        // A pipe loaded from disk kept its pressure.
        if (this.interfaces == null) {
            this.scheduleRunUpdate();
        }
        this.connections();
    }

    public void scheduleRunUpdate() {
        this.runChanged = true;
    }

    protected void onRunChanged() {
        FluidPropagator.propagateChangedPipe(this.getWorld(), this.getPos(),
            this.blockEntity.getBlockState());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.interfaces == null) {
            return;
        }
        World world = this.getWorld();
        BlockPos pos = this.getPos();
        if (world.isRemote) {
            this.interfaces.values().forEach(connection -> {
                connection.spawnParticles(world, pos);
                connection.tickFlowProgress();
            });
            return;
        }

        if (this.runChanged) {
            this.runChanged = false;
            this.onRunChanged();
        }
        if (this.phase == Phase.WAIT_FOR_PUMPS) {
            this.phase = Phase.FLIP_FLOWS;
            return;
        }
        boolean changed = false;
        for (PipeConnection connection : this.interfaces.values()) {
            changed |= connection.flipFlowsIfPressureReversed();
            connection.manageSource(world, pos);
        }
        if (changed) {
            this.blockEntity.notifyUpdate();
        }
        if (this.phase == Phase.FLIP_FLOWS) {
            this.phase = Phase.IDLE;
            return;
        }

        // A lone source does not feed itself.
        PipeConnection singleSource = null;
        FluidStack available = null;
        for (PipeConnection connection : this.interfaces.values()) {
            FluidStack incoming = connection.getProvidedFluid();
            if (incoming == null) {
                continue;
            }
            if (available == null) {
                singleSource = connection;
                available = incoming;
            } else if (available.isFluidEqual(incoming)) {
                singleSource = null;
                available = incoming;
            } else {
                FluidReactions.pipeCollision(world, pos, available.getFluid(), incoming.getFluid());
                return;
            }
        }

        changed = false;
        for (PipeConnection connection : this.interfaces.values()) {
            EnumFacing side = connection.side;
            changed |= connection.manageFlows(world, pos,
                singleSource != connection ? available : null,
                fluid -> this.canPullFluidFrom(fluid, this.blockEntity.getBlockState(), side));
        }
        if (changed) {
            this.blockEntity.notifyUpdate();
        }
        this.interfaces.values().forEach(PipeConnection::tickFlowProgress);
    }

    @Override
    public void onBlockChanged(IBlockState oldState) {
        this.scheduleRunUpdate();
    }

    /**
     * A block placed or taken on an open side. Other pipes announce themselves, and liquids are
     * an open end's own business.
     */
    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        Block neighbour = this.getWorld().getBlockState(neighborPos).getBlock();
        BlockPos pos = this.getPos();
        if (neighbour instanceof BlockLiquid
            || FluidPropagator.getPipe(this.getWorld(), neighborPos) != null) {
            return;
        }
        EnumFacing side = EnumFacing.getFacingFromVector(neighborPos.getX() - pos.getX(),
            neighborPos.getY() - pos.getY(), neighborPos.getZ() - pos.getZ());
        if (this.canHaveFlowToward(this.blockEntity.getBlockState(), side)) {
            this.scheduleRunUpdate();
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound transport = tag.getCompoundTag("Transport");
        for (EnumFacing side : EnumFacing.VALUES) {
            if (!transport.hasKey(side.getName())) {
                if (this.interfaces != null && clientPacket) {
                    this.interfaces.remove(side);
                }
                continue;
            }
            if (this.interfaces == null) {
                this.interfaces = new EnumMap<>(EnumFacing.class);
            }
            this.interfaces.computeIfAbsent(side, PipeConnection::new)
                .read(transport.getCompoundTag(side.getName()));
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        if (clientPacket && this.getWorld() != null) {
            this.connections();
        }
        if (this.interfaces == null) {
            return;
        }
        NBTTagCompound transport = new NBTTagCompound();
        this.interfaces.values()
            .forEach(connection -> transport.setTag(connection.side.getName(), connection.write()));
        tag.setTag("Transport", transport);
    }

    /** The finished flow leaving through a side, for the pipe on the other side to take. */
    public @Nullable FluidStack getProvidedOutwardFluid(EnumFacing side) {
        PipeConnection connection = this.getConnection(side);
        return connection == null ? null : connection.getOutboundFluid();
    }

    public @Nullable PipeConnection getConnection(EnumFacing side) {
        return this.connections().get(side);
    }

    public boolean hasAnyPressure() {
        return this.connections().values().stream().anyMatch(PipeConnection::hasPressure);
    }

    public void addPressure(EnumFacing side, boolean inbound, float pressure) {
        PipeConnection connection = this.getConnection(side);
        if (connection != null) {
            connection.addPressure(inbound, pressure);
            this.blockEntity.sendData();
        }
    }

    public void wipePressure() {
        if (this.interfaces != null) {
            for (EnumFacing side : EnumFacing.VALUES) {
                if (this.canHaveFlowToward(this.blockEntity.getBlockState(), side)) {
                    this.interfaces.computeIfAbsent(side, PipeConnection::new);
                } else {
                    this.interfaces.remove(side);
                }
            }
        }
        this.phase = Phase.WAIT_FOR_PUMPS;
        this.connections().values().forEach(PipeConnection::wipePressure);
        this.blockEntity.sendData();
    }

    private Map<EnumFacing, PipeConnection> connections() {
        if (this.interfaces == null) {
            this.interfaces = new EnumMap<>(EnumFacing.class);
            IBlockState state = this.blockEntity.getBlockState();
            for (EnumFacing side : EnumFacing.VALUES) {
                if (this.canHaveFlowToward(state, side)) {
                    this.interfaces.put(side, new PipeConnection(side));
                }
            }
        }
        return this.interfaces;
    }

    public boolean hasAnyFlow() {
        return this.interfaces != null && this.interfaces.values().stream().anyMatch(side -> side.flow != null);
    }

    /** Hands the flows to the block that takes this one's place. */
    public @Nullable Map<EnumFacing, PipeConnection> takeFlows() {
        return this.interfaces;
    }

    public void putFlows(@Nullable Map<EnumFacing, PipeConnection> flows) {
        this.interfaces = flows;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}

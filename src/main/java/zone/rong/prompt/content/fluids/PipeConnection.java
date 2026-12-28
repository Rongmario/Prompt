/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import zone.rong.prompt.client.FluidParticle;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import zone.rong.prompt.foundation.utility.BlockFace;

/** One open side of a pipe: the pressure on it, what lies beyond it and the flow through it. */
public class PipeConnection {

    public final EnumFacing side;

    private float inboundPressure;
    private float outwardPressure;

    @Nullable FlowSource source;
    @Nullable Flow flow;

    private @Nullable FluidNetwork network;

    /** The open end that was here, whose buffer the next one takes over. */
    private @Nullable FluidStack openBuffer;

    /** Set when a flow first reaches here, until the client has splashed it. */
    private boolean arrived;

    PipeConnection(EnumFacing side) {
        this.side = side;
    }

    public static final class Flow {

        public FluidStack fluid;
        public boolean inbound;
        public boolean complete;
        /** How far along the half block it has crept, from 0 to 1. */
        public float progress;
        /** The progress a tick earlier, to draw between the two. */
        public float previousProgress;

        private Flow(boolean inbound, FluidStack fluid) {
            this.inbound = inbound;
            this.fluid = fluid;
        }
    }

    public @Nullable Flow getFlow() {
        return this.flow;
    }

    /** What this side has finished bringing into the pipe. */
    @Nullable FluidStack getProvidedFluid() {
        return this.flow != null && this.flow.inbound && this.flow.complete ? this.flow.fluid : null;
    }

    @Nullable FluidStack getOutboundFluid() {
        return this.flow != null && !this.flow.inbound && this.flow.complete ? this.flow.fluid : null;
    }

    boolean flipFlowsIfPressureReversed() {
        if (this.flow == null) {
            return false;
        }
        boolean singlePressure = this.comparePressure() != 0
            && (this.inboundPressure == 0 || this.outwardPressure == 0);
        if (!singlePressure || this.comparePressure() < 0 == this.flow.inbound) {
            return false;
        }
        this.flow.inbound = !this.flow.inbound;
        if (!this.flow.complete) {
            this.flow = null;
        }
        return true;
    }

    void manageSource(World world, BlockPos pos) {
        if (this.source == null) {
            this.determineSource(world, pos);
        }
    }

    boolean determineSource(World world, BlockPos pos) {
        BlockFace location = new BlockFace(pos, this.side);
        BlockPos beyond = location.connectedPos();
        if (!world.isBlockLoaded(beyond)) {
            return false;
        }
        if (FluidPropagator.isOpenEnd(world, pos, this.side)) {
            OpenEndedPipe open = new OpenEndedPipe(world, location);
            open.buffer.setFluid(this.openBuffer);
            this.openBuffer = null;
            this.source = open;
        } else if (FluidPropagator.hasFluidCapability(world, beyond, this.side.getOpposite())) {
            this.source = new FlowSource.Handler(location);
        } else if (FluidPropagator.getPipe(world, beyond) != null) {
            this.source = new FlowSource.OtherPipe(location);
        } else {
            this.source = new FlowSource.Blocked(location);
        }
        return true;
    }

    boolean manageFlows(World world, BlockPos pos, @Nullable FluidStack internal,
                        Predicate<FluidStack> extraction) {
        FluidNetwork retained = this.network;
        this.network = null;
        if (this.source == null && !this.determineSource(world, pos)) {
            return false;
        }
        if (this.flow == null) {
            if (!this.hasPressure()) {
                return false;
            }
            boolean prioritizeInbound = this.comparePressure() < 0;
            for (boolean first : new boolean[] {true, false}) {
                boolean inbound = prioritizeInbound == first;
                if (this.pressure(inbound) != 0 && this.startFlow(inbound,
                    inbound ? this.source.provideFluid(world, extraction) : internal)) {
                    return true;
                }
            }
            return false;
        }

        FluidStack provided = this.flow.inbound ? this.source.provideFluid(world, extraction) : internal;
        if (!this.hasPressure() || provided == null || !provided.isFluidEqual(this.flow.fluid)) {
            this.flow = null;
            return true;
        }
        if (this.flow.inbound != this.comparePressure() < 0) {
            boolean inbound = !this.flow.inbound;
            FluidStack replacement = inbound ? provided : internal;
            if (replacement != null) {
                FluidPropagator.resetAffectedFluidNetworks(world, pos, this.side);
                this.startFlow(inbound,
                    inbound ? this.source.provideFluid(world, extraction) : internal);
                return true;
            }
        }
        if (!this.source.isEndpoint() || !this.flow.inbound) {
            return false;
        }
        this.network = retained != null ? retained
            : new FluidNetwork(world, new BlockFace(pos, this.side), this.source);
        this.network.tick();
        return false;
    }

    private boolean startFlow(boolean inbound, @Nullable FluidStack fluid) {
        if (fluid == null || fluid.amount <= 0) {
            return false;
        }
        this.flow = new Flow(inbound, fluid.copy());
        return true;
    }

    /** Client only. */
    void spawnParticles(World world, BlockPos pos) {
        if (this.flow != null) {
            FluidParticle.atPipe(world, pos, this.side, this.flow, this.arrived);
        }
        this.arrived = false;
    }

    void tickFlowProgress() {
        if (this.flow == null) {
            return;
        }
        float speed = 1 / 32f
            + MathHelper.clamp(this.pressure(this.flow.inbound) / 128f, 0, 1) * 31 / 32f;
        this.flow.previousProgress = this.flow.progress;
        this.flow.progress = Math.min(this.flow.progress + speed, 1);
        if (this.flow.progress >= 1) {
            this.flow.complete = true;
        }
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.hasPressure()) {
            tag.setFloat("InboundPressure", this.inboundPressure);
            tag.setFloat("OutwardPressure", this.outwardPressure);
        }
        if (this.flow != null) {
            NBTTagCompound data = this.flow.fluid.writeToNBT(new NBTTagCompound());
            data.setBoolean("In", this.flow.inbound);
            data.setBoolean("Complete", this.flow.complete);
            data.setFloat("Progress", this.flow.progress);
            tag.setTag("Flow", data);
        }
        FluidStack buffered = this.source instanceof OpenEndedPipe open
            ? open.buffer.getFluid() : this.openBuffer;
        if (buffered != null) {
            tag.setTag("OpenEnd", buffered.writeToNBT(new NBTTagCompound()));
        }
        return tag;
    }

    void read(NBTTagCompound tag) {
        this.inboundPressure = tag.getFloat("InboundPressure");
        this.outwardPressure = tag.getFloat("OutwardPressure");
        this.source = null;
        this.openBuffer = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("OpenEnd"));
        NBTTagCompound data = tag.getCompoundTag("Flow");
        boolean dry = this.flow == null;
        FluidStack fluid = tag.hasKey("Flow") ? FluidStack.loadFluidStackFromNBT(data) : null;
        if (fluid == null) {
            this.flow = null;
            return;
        }
        this.flow = new Flow(data.getBoolean("In"), fluid);
        this.flow.complete = data.getBoolean("Complete");
        this.flow.progress = data.getFloat("Progress");
        this.flow.previousProgress = this.flow.progress;
        this.arrived |= dry;
    }

    /** Positive when the pressure out of this side is the greater. */
    public float comparePressure() {
        return this.outwardPressure - this.inboundPressure;
    }

    public float pressure(boolean inbound) {
        return inbound ? this.inboundPressure : this.outwardPressure;
    }

    public boolean hasPressure() {
        return this.inboundPressure != 0 || this.outwardPressure != 0;
    }

    void addPressure(boolean inbound, float pressure) {
        if (inbound) {
            this.inboundPressure += pressure;
        } else {
            this.outwardPressure += pressure;
        }
    }

    public void setPressure(boolean inbound, float pressure) {
        if (inbound) {
            this.inboundPressure = pressure;
        } else {
            this.outwardPressure = pressure;
        }
    }

    void wipePressure() {
        this.inboundPressure = 0;
        this.outwardPressure = 0;
        if (this.source instanceof OpenEndedPipe open) {
            this.openBuffer = open.buffer.getFluid();
        }
        this.source = null;
        this.resetNetwork();
    }

    void resetNetwork() {
        if (this.network != null) {
            this.network.reset();
        }
    }
}

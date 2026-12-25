/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.foundation.utility.BlockFace;

/** What lies beyond one side of a pipe. */
public abstract class FlowSource {

    final BlockFace location;

    FlowSource(BlockFace location) {
        this.location = location;
    }

    /** One millibucket of what could be drawn from here. */
    public @Nullable FluidStack provideFluid(World world, Predicate<FluidStack> extraction) {
        IFluidHandler handler = this.provideHandler(world);
        if (handler == null) {
            return null;
        }
        FluidStack immediate = handler.drain(1, false);
        if (immediate != null && extraction.test(immediate)) {
            return immediate;
        }
        for (IFluidTankProperties tank : handler.getTankProperties()) {
            FluidStack contained = tank.getContents();
            if (contained == null || contained.amount == 0 || !extraction.test(contained)) {
                continue;
            }
            FluidStack wanted = contained.copy();
            wanted.amount = 1;
            return handler.drain(wanted, false);
        }
        return null;
    }

    /** An end of the run, where fluid goes in or comes out. */
    public boolean isEndpoint() {
        return false;
    }

    public @Nullable IFluidHandler provideHandler(World world) {
        return null;
    }

    static final class Handler extends FlowSource {

        Handler(BlockFace location) {
            super(location);
        }

        @Override
        public boolean isEndpoint() {
            return true;
        }

        @Override
        public @Nullable IFluidHandler provideHandler(World world) {
            if (!world.isBlockLoaded(this.location.connectedPos())) {
                return null;
            }
            TileEntity blockEntity = world.getTileEntity(this.location.connectedPos());
            return blockEntity == null ? null : blockEntity.getCapability(
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, this.location.face().getOpposite());
        }
    }

    static final class OtherPipe extends FlowSource {

        OtherPipe(BlockFace location) {
            super(location);
        }

        @Override
        public @Nullable FluidStack provideFluid(World world, Predicate<FluidStack> extraction) {
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(world, this.location.connectedPos());
            if (pipe == null) {
                return null;
            }
            FluidStack fluid = pipe.getProvidedOutwardFluid(this.location.face().getOpposite());
            return fluid != null && extraction.test(fluid) ? fluid : null;
        }
    }

    static final class Blocked extends FlowSource {

        Blocked(BlockFace location) {
            super(location);
        }
    }
}

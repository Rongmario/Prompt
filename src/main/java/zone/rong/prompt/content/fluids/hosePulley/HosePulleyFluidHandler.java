/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.hosePulley;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.content.fluids.transfer.FluidDrainingBehaviour;
import zone.rong.prompt.content.fluids.transfer.FluidFillingBehaviour;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/** A buffer that trades whole blocks of fluid with the body the hose ends in. */
final class HosePulleyFluidHandler implements IFluidHandler {

    private final SmartFluidTank tank;
    private final FluidFillingBehaviour filler;
    private final FluidDrainingBehaviour drainer;
    private final Supplier<BlockPos> root;
    /** Whether the hose has come to rest. */
    private final BooleanSupplier working;

    HosePulleyFluidHandler(SmartFluidTank tank, FluidFillingBehaviour filler, FluidDrainingBehaviour drainer,
                           Supplier<BlockPos> root, BooleanSupplier working) {
        this.tank = tank;
        this.filler = filler;
        this.drainer = drainer;
        this.root = root;
        this.working = working;
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        FluidStack held = this.tank.getFluid();
        if (held == null || held.amount == 0) {
            held = this.working.getAsBoolean() ? this.drainer.getDrainableFluid(this.root.get()) : null;
        }
        return new IFluidTankProperties[] {new FluidTankProperties(held, this.tank.getCapacity())};
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        FluidStack held = this.tank.getFluid();
        if (resource == null || resource.amount <= 0 || resource.getFluid().getBlock() == null
            || held != null && held.amount > 0 && !held.isFluidEqual(resource)) {
            return 0;
        }
        int accepted = resource.amount;
        int remaining = accepted;
        boolean deposited = false;
        if (this.working.getAsBoolean() && accepted + this.tank.getFluidAmount() >= Fluid.BUCKET_VOLUME
            && this.filler.tryDeposit(resource.getFluid(), this.root.get(), !doFill)) {
            this.drainer.counterpartActed();
            remaining -= Fluid.BUCKET_VOLUME;
            deposited = true;
        }
        if (remaining <= 0) {
            if (doFill) {
                this.tank.drainInternal(-remaining, true);
            }
            return accepted;
        }
        return this.tank.fillInternal(new FluidStack(resource, remaining), doFill)
            + (deposited ? Fluid.BUCKET_VOLUME : 0);
    }

    @Override
    public @Nullable FluidStack drain(FluidStack resource, boolean doDrain) {
        return this.draw(resource.amount, resource, doDrain);
    }

    @Override
    public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
        return this.draw(maxDrain, null, doDrain);
    }

    private @Nullable FluidStack draw(int maxDrain, @Nullable FluidStack wanted, boolean doDrain) {
        FluidStack held = this.tank.getFluid();
        if (held != null && held.amount > 0 && wanted != null && !held.isFluidEqual(wanted)) {
            return null;
        }
        if (this.tank.getFluidAmount() >= Fluid.BUCKET_VOLUME || !this.working.getAsBoolean()) {
            return this.tank.drainInternal(maxDrain, doDrain);
        }
        BlockPos pos = this.root.get();
        FluidStack found = this.drainer.getDrainableFluid(pos);
        if (found == null) {
            // Nothing is known yet, so this only sets the search going.
            this.drainer.pullNext(pos, true);
            return this.tank.drainInternal(maxDrain, doDrain);
        }
        if (held != null && held.amount > 0 && !held.isFluidEqual(found)
            || wanted != null && !found.isFluidEqual(wanted)
            || !this.drainer.pullNext(pos, !doDrain)) {
            return this.tank.drainInternal(maxDrain, doDrain);
        }
        this.filler.counterpartActed();
        int available = Fluid.BUCKET_VOLUME + this.tank.getFluidAmount();
        int drained = Math.min(maxDrain, available);
        if (doDrain) {
            this.tank.setFluid(available > drained ? new FluidStack(found, available - drained) : null);
        }
        return new FluidStack(found, drained);
    }
}

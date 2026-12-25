/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/** A structure's tanks, which only give and take while the two interfaces are joined. */
class InterfaceFluidHandler implements IFluidHandler {

    private final PortableStorageInterfaceBlockEntity owner;
    private final IFluidHandler wrapped;

    InterfaceFluidHandler(PortableStorageInterfaceBlockEntity owner, IFluidHandler wrapped) {
        this.owner = owner;
        this.wrapped = wrapped;
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        return this.wrapped.getTankProperties();
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        if (!this.owner.canTransfer()) {
            return 0;
        }
        int filled = this.wrapped.fill(resource, doFill);
        if (doFill && filled > 0) {
            this.owner.onContentTransferred();
        }
        return filled;
    }

    @Override
    public @Nullable FluidStack drain(FluidStack resource, boolean doDrain) {
        return this.owner.canTransfer() ? this.moved(this.wrapped.drain(resource, doDrain), doDrain) : null;
    }

    @Override
    public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
        return this.owner.canTransfer() ? this.moved(this.wrapped.drain(maxDrain, doDrain), doDrain) : null;
    }

    private @Nullable FluidStack moved(@Nullable FluidStack drained, boolean doDrain) {
        if (doDrain && drained != null && drained.amount > 0) {
            this.owner.onContentTransferred();
        }
        return drained;
    }
}

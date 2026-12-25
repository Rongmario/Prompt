/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import javax.annotation.Nullable;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/**
 * A creative fluid tank. What it is set to never runs out, and whatever is piped in is lost.
 */
public class CreativeFluidTankBlockEntity extends FluidTankBlockEntity {

    @Override
    protected SmartFluidTank createTank() {
        return new Endless(FluidsConfig.FLUID_TANK_CAPACITY, fluid -> {
            this.markDirty();
            this.sendData();
        });
    }

    @Override
    public void takeFluid(FluidStack fluid) {
        if (this.getTank().getFluid() == null) {
            this.getTank().setFluid(fluid.copy());
        }
    }

    /** Always full of whatever it was last set to. */
    public static class Endless extends SmartFluidTank {

        public Endless(int capacity, java.util.function.Consumer<FluidStack> updateCallback) {
            super(capacity, updateCallback);
        }

        @Override
        public void setFluid(@Nullable FluidStack stack) {
            if (stack != null) {
                stack = stack.copy();
                stack.amount = this.getCapacity();
            }
            super.setFluid(stack);
        }

        @Override
        public void setCapacity(int capacity) {
            super.setCapacity(capacity);
            if (this.fluid != null) {
                this.fluid.amount = capacity;
            }
        }

        @Override
        public int fill(@Nullable FluidStack resource, boolean doFill) {
            return resource == null ? 0 : resource.amount;
        }

        @Override
        @Nullable
        public FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {
            return super.drain(resource, false);
        }

        @Override
        @Nullable
        public FluidStack drain(int maxDrain, boolean doDrain) {
            return super.drain(maxDrain, false);
        }
    }
}

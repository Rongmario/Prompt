/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.fluid;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * A tank that tells its owner when its contents change, which is what drives the sync and the
 * animated fill level.
 */
public class SmartFluidTank extends FluidTank {

    private final Consumer<FluidStack> updateCallback;

    public SmartFluidTank(int capacity, Consumer<FluidStack> updateCallback) {
        super(capacity);
        this.updateCallback = updateCallback;
    }

    @Override
    protected void onContentsChanged() {
        super.onContentsChanged();
        this.updateCallback.accept(this.getFluid());
    }

    @Override
    public void setFluid(@Nullable FluidStack stack) {
        super.setFluid(stack);
        this.updateCallback.accept(stack);
    }

    public boolean isEmpty() {
        return this.getFluidAmount() == 0;
    }
}

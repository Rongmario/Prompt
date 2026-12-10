/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.tank;

import net.minecraftforge.fluids.FluidStack;

/**
 * A creative fluid tank. Whatever is put in it never runs out and never fills up.
 */
public class CreativeFluidTankBlockEntity extends FluidTankBlockEntity {

    @Override
    public void lazyTick() {
        super.lazyTick();
        FluidStack held = this.getTank().getFluid();
        if (held != null && held.amount != this.getTank().getCapacity()) {
            held.amount = this.getTank().getCapacity();
        }
    }
}

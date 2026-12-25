/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.fluid;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/**
 * Several tanks behind one handler, as {@code CombinedInvWrapper} does for items.
 *
 * <p>1.12.2's {@link IFluidHandler} exposes tanks only as properties, not by index, so the indexed
 * accessors a ported recipe needs are added here over the backing tanks directly.
 */
public class CombinedTankWrapper implements IFluidHandler {

    protected final FluidTank[] tanks;

    private boolean enforceVariety;

    public CombinedTankWrapper(FluidTank... tanks) {
        this.tanks = tanks;
    }

    /**
     * Fills a tank already holding that fluid, and otherwise an empty one, rather than topping up
     * the first tank that will take it. This is what keeps two ingredients in two tanks.
     */
    public CombinedTankWrapper enforceVariety() {
        this.enforceVariety = true;
        return this;
    }

    public int getTanks() {
        return this.tanks.length;
    }

    public @Nullable FluidStack getFluidInTank(int tank) {
        return this.tanks[tank].getFluid();
    }

    public int getTankCapacity(int tank) {
        return this.tanks[tank].getCapacity();
    }

    public FluidTank getTank(int tank) {
        return this.tanks[tank];
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        IFluidTankProperties[] properties = new IFluidTankProperties[this.tanks.length];
        for (int index = 0; index < this.tanks.length; index++) {
            properties[index] = this.tanks[index].getTankProperties()[0];
        }
        return properties;
    }

    @Override
    public int fill(@Nullable FluidStack resource, boolean doFill) {
        if (resource == null || resource.amount <= 0) {
            return 0;
        }

        FluidStack remaining = resource.copy();
        int filled = 0;

        // A matching tank first, then an empty one. Without the two passes, the second ingredient
        // of a recipe would be refused because the first tank is only part full.
        for (boolean matchingOnly : new boolean[] { true, false }) {
            for (FluidTank tank : this.tanks) {
                FluidStack held = tank.getFluid();
                boolean matches = held != null && held.isFluidEqual(remaining);
                if (matchingOnly != matches) {
                    continue;
                }
                int accepted = tank.fill(remaining, doFill);
                remaining.amount -= accepted;
                filled += accepted;
                if (remaining.amount <= 0) {
                    return filled;
                }
                if (this.enforceVariety && accepted > 0) {
                    return filled;
                }
            }
        }

        return filled;
    }

    @Override
    public @Nullable FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {
        if (resource == null || resource.amount <= 0) {
            return null;
        }

        FluidStack wanted = resource.copy();
        FluidStack drained = null;
        for (FluidTank tank : this.tanks) {
            FluidStack fromTank = tank.drain(wanted, doDrain);
            if (fromTank == null || fromTank.amount == 0) {
                continue;
            }
            wanted.amount -= fromTank.amount;
            drained = add(drained, fromTank);
            if (wanted.amount <= 0) {
                break;
            }
        }
        return drained;
    }

    @Override
    public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
        FluidStack drained = null;
        int remaining = maxDrain;
        for (FluidTank tank : this.tanks) {
            FluidStack fromTank = drained == null ? tank.drain(remaining, doDrain)
                : tank.drain(new FluidStack(drained, remaining), doDrain);
            if (fromTank == null || fromTank.amount == 0) {
                continue;
            }
            remaining -= fromTank.amount;
            drained = add(drained, fromTank);
            if (remaining <= 0) {
                break;
            }
        }
        return drained;
    }

    /**
     * Only ever sums stacks of the same fluid, since a handler cannot return a mixture.
     */
    private static FluidStack add(@Nullable FluidStack into, FluidStack more) {
        if (into == null) {
            return more.copy();
        }
        if (into.isFluidEqual(more)) {
            into.amount += more.amount;
        }
        return into;
    }
}

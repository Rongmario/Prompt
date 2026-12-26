/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.Train;

/** Wait for the tanks to hold more, less or exactly so many buckets of a fluid. */
public class FluidThresholdCondition extends CargoThresholdCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "fluid_threshold");
    }

    @Override
    protected long target() {
        return super.target() * 1000;
    }

    @Override
    protected long measure(Train train) {
        FilterItemStack filter =
            FilterItemStack.of(new ItemStack(this.data.getCompoundTag("Item")));
        long[] found = new long[1];
        for (Carriage carriage : train.carriages) {
            carriage.withStorage(storage -> {
                for (IFluidTankProperties tank : storage.getFluids().getTankProperties()) {
                    FluidStack fluid = tank.getContents();
                    if (fluid != null && filter.test(fluid, true)) {
                        found[0] += fluid.amount;
                    }
                }
            });
        }
        return found[0];
    }

    @Override
    protected int unit() {
        return 1000;
    }

    @Override
    protected String unitName() {
        return "B";
    }
}

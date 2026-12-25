/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import org.jspecify.annotations.Nullable;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

public class TankManipulationBehaviour
    extends CapManipulationBehaviourBase<IFluidHandler, TankManipulationBehaviour> {

    public static final BehaviourType<TankManipulationBehaviour> OBSERVE = new BehaviourType<>();

    public TankManipulationBehaviour(SmartBlockEntity blockEntity, InterfaceProvider target) {
        super(blockEntity, target);
    }

    @Override
    protected Capability<IFluidHandler> capability() {
        return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
    }

    /** Drains the first tank holding a fluid the filter lets through. */
    public @Nullable FluidStack extractAny() {
        boolean simulate = this.simulateNext;
        this.simulateNext = false;
        if (this.targetCapability == null) {
            return null;
        }
        FilteringBehaviour filtering = this.blockEntity.getBehaviour(FilteringBehaviour.TYPE);
        for (IFluidTankProperties tank : this.targetCapability.getTankProperties()) {
            FluidStack fluid = tank.getContents();
            if (fluid == null || fluid.amount == 0
                || filtering != null && !filtering.test(fluid)) {
                continue;
            }
            FluidStack drained = this.targetCapability.drain(fluid, !simulate);
            if (drained != null && drained.amount > 0) {
                return drained;
            }
        }
        return null;
    }

    @Override
    public BehaviourType<?> getType() {
        return OBSERVE;
    }
}

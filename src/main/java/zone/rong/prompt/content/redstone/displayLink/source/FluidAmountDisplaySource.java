/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;

public class FluidAmountDisplaySource extends SingleLineDisplaySource {

    public FluidAmountDisplaySource() {
        super("fluid_amount");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SmartObserverBlockEntity;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof SmartObserverBlockEntity observer)) {
            return "";
        }
        TankManipulationBehaviour tank = observer.getBehaviour(TankManipulationBehaviour.OBSERVE);
        FilteringBehaviour filtering = observer.getBehaviour(FilteringBehaviour.TYPE);
        IFluidHandler handler = tank.getInventory();
        if (handler == null) {
            return "";
        }
        long collected = 0;
        for (IFluidTankProperties properties : handler.getTankProperties()) {
            FluidStack fluid = properties.getContents();
            if (fluid != null && filtering.test(fluid)) {
                collected += fluid.amount;
            }
        }
        return collected + "mB";
    }
}

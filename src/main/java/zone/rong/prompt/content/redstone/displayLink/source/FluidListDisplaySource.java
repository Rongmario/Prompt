/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.ValueListDisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;

public class FluidListDisplaySource extends ValueListDisplaySource {

    public FluidListDisplaySource() {
        super("list_fluids");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SmartObserverBlockEntity;
    }

    @Override
    protected List<Entry> provideEntries(DisplayLinkContext context, int maxRows) {
        if (!(context.getSourceBlockEntity() instanceof SmartObserverBlockEntity observer)) {
            return List.of();
        }
        TankManipulationBehaviour tank = observer.getBehaviour(TankManipulationBehaviour.OBSERVE);
        FilteringBehaviour filtering = observer.getBehaviour(FilteringBehaviour.TYPE);
        IFluidHandler handler = tank.getInventory();
        if (handler == null) {
            return List.of();
        }
        Map<String, Long> amounts = new HashMap<>();
        for (IFluidTankProperties properties : handler.getTankProperties()) {
            FluidStack fluid = properties.getContents();
            if (fluid != null && filtering.test(fluid)) {
                amounts.merge(fluid.getLocalizedName(), (long) fluid.amount, Long::sum);
            }
        }
        return amounts.entrySet().stream()
            .map(entry -> new Entry(entry.getValue(), entry.getKey()))
            .sorted(Comparator.comparingLong(Entry::value).reversed()
                .thenComparing(Entry::name))
            .limit(maxRows)
            .toList();
    }

    @Override
    protected boolean valueFirst() {
        return false;
    }

    @Override
    protected String format(DisplayLinkContext context, long amount) {
        return this.shortenNumbers(context) && amount >= 1000
            ? amount / 100 / 10.0F + "B" : amount + "mB";
    }

    @Override
    protected List<String> flapValue(DisplayLinkContext context, long amount) {
        return this.shortenNumbers(context) && amount >= 1000
            ? List.of(String.valueOf(amount / 100 / 10.0F), "B")
            : List.of(Long.toString(amount), "mB");
    }

    @Override
    protected String flapUnitCycle() {
        return "fluid_units";
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * A smart fluid pipe. Only the fluid its filter names passes through it.
 */
public class SmartFluidPipeBlockEntity extends SmartBlockEntity {

    private FilteringBehaviour filtering;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.filtering = new FilteringBehaviour(this);
        behaviours.add(this.filtering);
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    /** Whether this pipe lets the fluid through. An empty filter passes everything. */
    public boolean passes(FluidStack fluid) {
        ItemStack filter = this.filtering.getFilter();
        if (filter.isEmpty() || fluid == null) {
            return true;
        }
        FluidStack filtered = FluidUtil.getFluidContained(filter);
        return filtered != null && filtered.getFluid() == fluid.getFluid();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import net.minecraftforge.fluids.FluidStack;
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
        this.registerAwardables(behaviours, AllAdvancements.WATER_SUPPLY, AllAdvancements.CROSS_STREAMS);
        this.filtering = new FilteringBehaviour(this, FilterSlots.smartPipe()).forFluids()
            .withCallback(stack -> {
                FluidTransportBehaviour pipe = this.getBehaviour(FluidTransportBehaviour.TYPE);
                if (this.hasWorld() && pipe != null) {
                    pipe.scheduleRunUpdate();
                }
            });
        behaviours.add(this.filtering);
        behaviours.add(new StraightPipeBlockEntity.StraightTransport(this, (state, side) ->
            state.getBlock() instanceof SmartFluidPipeBlock
                && SmartFluidPipeBlock.getPipeAxis(state) == side.getAxis()) {
            @Override
            public boolean canPullFluidFrom(FluidStack fluid, IBlockState state, EnumFacing side) {
                return SmartFluidPipeBlockEntity.this.passes(fluid);
            }
        });
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    /** Whether this pipe lets the fluid through. An empty filter passes everything. */
    public boolean passes(FluidStack fluid) {
        return fluid == null || this.filtering.test(fluid);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pump;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.fluids.pipes.FluidNetwork;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlockEntity;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A mechanical pump. It pulls fluid out of whatever the pipes behind it reach and pushes it into
 * whatever the pipes in front of it reach.
 *
 * <p>Create's pump sends a pressure wave down the pipes and every segment carries its own flow.
 * Prompt moves fluid straight from one end of the run to the other, at a rate its speed sets. See
 * {@code docs/divergences.md}.
 */
public class PumpBlockEntity extends KineticBlockEntity {

    /** Millibuckets a second at the slowest useful speed, scaled by rotation. */
    private static final int BASE_TRANSFER_RATE = 50;

    public PumpBlockEntity() {
        this.setLazyTickRate(10);
    }

    /** Every smart pipe on the run has to accept the fluid before it moves. */
    private static boolean passesFilters(List<SmartFluidPipeBlockEntity> filters,
                                         FluidStack fluid) {
        for (SmartFluidPipeBlockEntity filter : filters) {
            if (!filter.passes(fluid)) {
                return false;
            }
        }
        return true;
    }

    private EnumFacing getFront() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof PumpBlock
            ? state.getValue(PumpBlock.FACING) : EnumFacing.NORTH;
    }

    public int getTransferRate() {
        float speed = Math.abs(this.getSpeed());
        return speed == 0 ? 0 : MathHelper.clamp((int) (speed * BASE_TRANSFER_RATE / 16), 1, 2000);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        int rate = this.getTransferRate();
        if (rate == 0) {
            return;
        }
        boolean reversed = this.getSpeed() < 0;
        EnumFacing front = reversed ? this.getFront().getOpposite() : this.getFront();

        List<SmartFluidPipeBlockEntity> filters = new ArrayList<>();
        List<IFluidHandler> sources = FluidNetwork.findHandlers(this.world,
            this.pos.offset(front.getOpposite()), front, filters);
        List<IFluidHandler> targets = FluidNetwork.findHandlers(this.world,
            this.pos.offset(front), front.getOpposite(), filters);
        if (sources.isEmpty() || targets.isEmpty()) {
            return;
        }

        int remaining = rate;
        for (IFluidHandler source : sources) {
            if (remaining <= 0) {
                break;
            }
            FluidStack available = source.drain(remaining, false);
            if (available == null || available.amount == 0 || !passesFilters(filters, available)) {
                continue;
            }
            for (IFluidHandler target : targets) {
                if (target == source) {
                    continue;
                }
                int accepted = target.fill(available.copy(), false);
                if (accepted <= 0) {
                    continue;
                }
                FluidStack moved = source.drain(accepted, true);
                if (moved == null || moved.amount == 0) {
                    continue;
                }
                target.fill(moved, true);
                remaining -= moved.amount;
                break;
            }
        }
    }
}

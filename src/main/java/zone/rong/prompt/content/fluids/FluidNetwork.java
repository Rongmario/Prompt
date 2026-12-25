/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.foundation.utility.BlockFace;

/**
 * Moves fluid from one source to every end its flows have reached. The search follows the flows as
 * they arrive, so nothing is delivered before the fluid has crept the whole way.
 */
final class FluidNetwork {

    private static final int CYCLES_PER_TICK = 16;

    private final World world;
    private final BlockFace start;
    private final FlowSource source;

    private final List<BlockFace> queued = new ArrayList<>();
    private final Map<BlockFace, PipeConnection> frontier = new LinkedHashMap<>();
    private final Set<BlockPos> visited = new HashSet<>();
    private final Map<BlockFace, FlowSource> targets = new LinkedHashMap<>();

    private @Nullable FluidStack fluid;
    private int transferSpeed;
    private int pauseBeforePropagation;

    FluidNetwork(World world, BlockFace start, FlowSource source) {
        this.world = world;
        this.start = start;
        this.source = source;
        this.reset();
    }

    void tick() {
        if (this.pauseBeforePropagation > 0) {
            this.pauseBeforePropagation--;
            return;
        }
        this.propagate();
        if (!this.targets.isEmpty()) {
            this.transfer();
        }
    }

    private void propagate() {
        for (int cycle = 0; cycle < CYCLES_PER_TICK; cycle++) {
            boolean grew = false;
            for (Iterator<BlockFace> iterator = this.queued.iterator(); iterator.hasNext();) {
                BlockFace face = iterator.next();
                if (!this.world.isBlockLoaded(face.pos())) {
                    continue;
                }
                PipeConnection connection = this.get(face);
                if (connection != null) {
                    if (face.equals(this.start)) {
                        this.transferSpeed = (int) Math.max(1, connection.pressure(true) / 2f);
                    }
                    this.frontier.put(face, connection);
                }
                iterator.remove();
            }

            for (Iterator<Map.Entry<BlockFace, PipeConnection>> iterator =
                 this.frontier.entrySet().iterator(); iterator.hasNext();) {
                Map.Entry<BlockFace, PipeConnection> entry = iterator.next();
                BlockFace face = entry.getKey();
                PipeConnection connection = entry.getValue();
                PipeConnection.Flow flow = connection.flow;
                if (flow == null) {
                    continue;
                }
                if (this.fluid != null && !flow.fluid.isFluidEqual(this.fluid)) {
                    iterator.remove();
                    continue;
                }
                if (!flow.inbound) {
                    if (connection.comparePressure() >= 0) {
                        iterator.remove();
                    }
                    continue;
                }
                if (!flow.complete) {
                    continue;
                }
                if (this.fluid == null) {
                    this.fluid = flow.fluid;
                }
                boolean done = true;
                for (EnumFacing side : EnumFacing.VALUES) {
                    if (side == face.face()) {
                        continue;
                    }
                    BlockFace beside = new BlockFace(face.pos(), side);
                    PipeConnection adjacent = this.get(beside);
                    if (adjacent == null) {
                        continue;
                    }
                    PipeConnection.Flow out = adjacent.flow;
                    if (out == null) {
                        // A branch could still appear.
                        if (adjacent.hasPressure() && adjacent.pressure(false) > 0) {
                            done = false;
                        }
                        continue;
                    }
                    if (out.inbound) {
                        if (adjacent.comparePressure() > 0) {
                            done = false;
                        }
                        continue;
                    }
                    if (!out.complete
                        || adjacent.source == null && !adjacent.determineSource(this.world, face.pos())) {
                        done = false;
                        continue;
                    }
                    if (adjacent.source.isEndpoint()) {
                        this.targets.put(beside, adjacent.source);
                        continue;
                    }
                    if (this.visited.add(beside.connectedPos())) {
                        this.queued.add(new BlockFace(beside.connectedPos(), side.getOpposite()));
                        grew = true;
                    }
                }
                if (done) {
                    iterator.remove();
                }
            }
            if (!grew) {
                break;
            }
        }
    }

    private void transfer() {
        if (this.world.getTotalWorldTime() % 40 == 0) {
            this.targets.entrySet().removeIf(entry -> {
                PipeConnection connection = this.get(entry.getKey());
                return connection == null || connection.source == null
                    || !connection.source.isEndpoint();
            });
        }

        int speed = this.transferSpeed;
        Map<IFluidHandler, Integer> accumulated = new IdentityHashMap<>();
        for (boolean simulate : new boolean[] {true, false}) {
            IFluidHandler from = this.source.provideHandler(this.world);
            if (from == null) {
                return;
            }
            FluidStack transfer = this.draw(from, speed, !simulate);
            if (transfer == null) {
                return;
            }
            if (simulate) {
                speed = transfer.amount;
            }

            List<FlowSource> outputs = new ArrayList<>(this.targets.values());
            while (!outputs.isEmpty() && transfer.amount > 0) {
                int share = transfer.amount / outputs.size();
                int remainder = transfer.amount % outputs.size();
                for (Iterator<FlowSource> iterator = outputs.iterator(); iterator.hasNext();) {
                    FlowSource output = iterator.next();
                    int wanted = share;
                    if (remainder > 0) {
                        wanted++;
                        remainder--;
                    }
                    if (transfer.amount == 0) {
                        break;
                    }
                    IFluidHandler to = output.provideHandler(this.world);
                    if (to == null) {
                        iterator.remove();
                        continue;
                    }
                    int offered = simulate ? wanted + accumulated.getOrDefault(to, 0) : wanted;
                    FluidStack divided = transfer.copy();
                    divided.amount = offered;
                    int filled = offered == 0 ? 0 : to.fill(divided, !simulate);
                    if (simulate) {
                        accumulated.put(to, filled);
                        filled -= offered - wanted;
                    }
                    transfer.amount -= filled;
                    if (filled < wanted) {
                        iterator.remove();
                    }
                }
            }
            if (simulate) {
                speed -= transfer.amount;
                if (speed <= 0) {
                    return;
                }
            } else if (transfer.amount > 0) {
                // A target took less than it offered to, so the rest goes back.
                from.fill(transfer, true);
            }
        }
    }

    private @Nullable FluidStack draw(IFluidHandler from, int amount, boolean execute) {
        for (IFluidTankProperties tank : from.getTankProperties()) {
            FluidStack contained = tank.getContents();
            if (contained == null || contained.amount == 0 || !contained.isFluidEqual(this.fluid)) {
                continue;
            }
            FluidStack wanted = contained.copy();
            wanted.amount = amount;
            FluidStack drawn = from.drain(wanted, execute);
            if (drawn != null && drawn.amount > 0) {
                return drawn;
            }
            break;
        }
        FluidStack generic = from.drain(amount, false);
        if (generic == null || generic.amount == 0 || !generic.isFluidEqual(this.fluid)) {
            return null;
        }
        return execute ? from.drain(amount, true) : generic;
    }

    void reset() {
        this.frontier.clear();
        this.visited.clear();
        this.targets.clear();
        this.queued.clear();
        this.fluid = null;
        this.queued.add(this.start);
        this.pauseBeforePropagation = 2;
    }

    private @Nullable PipeConnection get(BlockFace face) {
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(this.world, face.pos());
        return pipe == null ? null : pipe.getConnection(face.face());
    }
}

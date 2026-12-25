/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import net.minecraft.init.Blocks;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

import zone.rong.prompt.content.fluids.pump.PumpBlock;
import zone.rong.prompt.content.fluids.pump.PumpBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

public final class FluidPropagator {

    private record Visit(int distance, BlockPos pos) {}

    private record PumpSide(PumpBlockEntity pump, EnumFacing side) {}

    private FluidPropagator() {}

    /** Wipes the pressure on a run and has every pump that reaches it lay it down again. */
    public static void propagateChangedPipe(World world, BlockPos pipePos, IBlockState pipeState) {
        if (world.isRemote) {
            return;
        }
        Deque<Visit> frontier = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        Set<PumpSide> pumps = new LinkedHashSet<>();
        frontier.add(new Visit(0, pipePos));
        while (!frontier.isEmpty()) {
            Visit visit = frontier.poll();
            if (!visited.add(visit.pos())) {
                continue;
            }
            IBlockState state =
                visit.pos().equals(pipePos) ? pipeState : world.getBlockState(visit.pos());
            FluidTransportBehaviour pipe = getPipe(world, visit.pos());
            if (pipe == null) {
                continue;
            }
            pipe.wipePressure();
            for (EnumFacing side : EnumFacing.VALUES) {
                if (!pipe.canHaveFlowToward(state, side)) {
                    continue;
                }
                BlockPos next = visit.pos().offset(side);
                if (!world.isBlockLoaded(next)) {
                    continue;
                }
                IBlockState nextState = world.getBlockState(next);
                if (world.getTileEntity(next) instanceof PumpBlockEntity pump) {
                    if (nextState.getBlock() instanceof PumpBlock
                        && nextState.getValue(PumpBlock.FACING).getAxis() == side.getAxis()) {
                        pumps.add(new PumpSide(pump, side.getOpposite()));
                    }
                    continue;
                }
                if (visited.contains(next)) {
                    continue;
                }
                FluidTransportBehaviour nextPipe = getPipe(world, next);
                if (nextPipe == null
                    || visit.distance() >= FluidsConfig.MECHANICAL_PUMP_RANGE
                    && !nextPipe.hasAnyPressure()) {
                    continue;
                }
                if (nextPipe.canHaveFlowToward(nextState, side.getOpposite())) {
                    frontier.add(new Visit(visit.distance() + 1, next));
                }
            }
        }
        pumps.forEach(pumpSide -> pumpSide.pump().updatePipesOnSide(pumpSide.side()));
    }

    public static void resetAffectedFluidNetworks(World world, BlockPos start, EnumFacing side) {
        Deque<BlockPos> frontier = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        frontier.add(start);
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.poll();
            if (!visited.add(pos)) {
                continue;
            }
            FluidTransportBehaviour pipe = getPipe(world, pos);
            if (pipe == null) {
                continue;
            }
            for (EnumFacing direction : EnumFacing.VALUES) {
                if (pos.equals(start) && direction != side) {
                    continue;
                }
                BlockPos next = pos.offset(direction);
                if (visited.contains(next)) {
                    continue;
                }
                PipeConnection connection = pipe.getConnection(direction);
                if (connection == null || connection.flow == null || !connection.flow.inbound) {
                    continue;
                }
                connection.resetNetwork();
                frontier.add(next);
            }
        }
    }

    public static @Nullable FluidTransportBehaviour getPipe(IBlockAccess world, BlockPos pos) {
        return BlockEntityBehaviour.get(world, pos, FluidTransportBehaviour.TYPE);
    }

    /** Whether fluid at this side of a pipe goes out into the world. */
    public static boolean isOpenEnd(World world, BlockPos pos, EnumFacing side) {
        BlockPos next = pos.offset(side);
        IBlockState state = world.getBlockState(next);
        FluidTransportBehaviour pipe = getPipe(world, next);
        if (pipe != null && pipe.canHaveFlowToward(state, side.getOpposite())) {
            return false;
        }
        if (state.getBlock() == Blocks.CAULDRON) {
            return true;
        }
        if (state.isSideSolid(world, next, side.getOpposite())
            || hasFluidCapability(world, next, side.getOpposite())) {
            return false;
        }
        return (state.getBlock().isReplaceable(world, next) || state.getMaterial().isReplaceable())
            && state.getBlockHardness(world, next) != -1;
    }

    public static boolean hasFluidCapability(IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity != null
            && blockEntity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
    }

    /** The axis of a pipe that only joins two opposite sides, or nothing. */
    public static EnumFacing.@Nullable Axis getStraightPipeAxis(int openSides) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (openSides == (1 << side.getIndex() | 1 << side.getOpposite().getIndex())) {
                return side.getAxis();
            }
        }
        return null;
    }
}

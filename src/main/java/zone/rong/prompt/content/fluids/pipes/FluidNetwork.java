/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.fluids.pump.PumpBlock;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;

/**
 * What a run of pipe reaches. Walking it from one side of a pump gives the fluid handlers on that
 * side, which is all a transfer needs to know.
 */
public final class FluidNetwork {

    /** The most pipes one side of a pump will follow. Create instead stops sixteen blocks out. */
    public static final int MAX_PIPES = 256;

    private FluidNetwork() {}

    public static boolean isPipe(IBlockState state) {
        return state.getBlock() instanceof FluidPipeBlock
            || state.getBlock() instanceof GlassFluidPipeBlock
            || state.getBlock() instanceof EncasedFluidPipeBlock
            || state.getBlock() instanceof SmartFluidPipeBlock
            || state.getBlock() instanceof FluidValveBlock;
    }

    /**
     * Every fluid handler a pipe run touches, starting at the block the pump faces.
     *
     * @param from the side of the start the search came from, which it will not walk back into
     */
    public static List<IFluidHandler> findHandlers(World world, BlockPos start, EnumFacing from) {
        return findHandlers(world, start, from, new ArrayList<>());
    }

    /**
     * The same walk, also collecting the smart pipes on the way, whose filters decide what the
     * pump may move.
     */
    public static List<IFluidHandler> findHandlers(World world, BlockPos start, EnumFacing from,
                                                   List<SmartFluidPipeBlockEntity> filters) {
        List<IFluidHandler> handlers = new ArrayList<>();
        IBlockState first = world.getBlockState(start);
        if (isPipe(first) && !carries(first, from)) {
            return handlers;
        }
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> frontier = new ArrayDeque<>();

        visited.add(start.offset(from));
        frontier.add(start);

        while (!frontier.isEmpty() && visited.size() <= MAX_PIPES) {
            BlockPos pos = frontier.poll();
            if (!visited.add(pos)) {
                continue;
            }
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof SmartFluidPipeBlock) {
                TileEntity blockEntity = world.getTileEntity(pos);
                if (blockEntity instanceof SmartFluidPipeBlockEntity pipe) {
                    filters.add(pipe);
                }
            }
            if (!isPipe(state)) {
                IFluidHandler handler = handlerAt(world, pos);
                if (handler != null) {
                    handlers.add(handler);
                }
                continue;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                if (!carries(state, side)) {
                    continue;
                }
                BlockPos next = pos.offset(side);
                IBlockState neighbour = world.getBlockState(next);
                if (!visited.contains(next)
                    && (!isPipe(neighbour) || carries(neighbour, side.getOpposite()))) {
                    frontier.add(next);
                }
            }
        }
        return handlers;
    }

    /** Whether a pipe or a pump opens towards that side. A shut valve does, though nothing gets through. */
    public static boolean isOpenAt(IBlockState state, EnumFacing side) {
        if (state.getBlock() instanceof FluidValveBlock) {
            return FluidValveBlock.getPipeAxis(state) == side.getAxis();
        }
        if (state.getBlock() instanceof GlassFluidPipeBlock) {
            return state.getValue(GlassFluidPipeBlock.AXIS) == side.getAxis();
        }
        if (state.getBlock() instanceof PumpBlock) {
            return state.getValue(PumpBlock.FACING).getAxis() == side.getAxis();
        }
        return isPipe(state);
    }

    private static boolean carries(IBlockState state, EnumFacing side) {
        return isOpenAt(state, side)
            && (!(state.getBlock() instanceof FluidValveBlock) || FluidValveBlock.isOpen(state));
    }

    private static IFluidHandler handlerAt(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if (blockEntity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side)) {
                return blockEntity.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
            }
        }
        return null;
    }
}

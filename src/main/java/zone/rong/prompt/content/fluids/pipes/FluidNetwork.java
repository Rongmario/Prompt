/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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

/**
 * What a run of pipe reaches. Walking it from one side of a pump gives the fluid handlers on that
 * side, which is all a transfer needs to know.
 */
public final class FluidNetwork {

    /** How far a pump will follow a pipe, as Create's own propagation is also capped. */
    public static final int MAX_PIPES = 256;

    private FluidNetwork() {}

    public static boolean isPipe(IBlockState state) {
        return state.getBlock() instanceof FluidPipeBlock
            || state.getBlock() instanceof GlassFluidPipeBlock
            || state.getBlock() instanceof EncasedFluidPipeBlock;
    }

    /**
     * Every fluid handler a pipe run touches, starting at the block the pump faces.
     *
     * @param from the side of the start the search came from, which it will not walk back into
     */
    public static List<IFluidHandler> findHandlers(World world, BlockPos start, EnumFacing from) {
        List<IFluidHandler> handlers = new ArrayList<>();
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
            if (!isPipe(state)) {
                IFluidHandler handler = handlerAt(world, pos);
                if (handler != null) {
                    handlers.add(handler);
                }
                continue;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                if (!canLeave(state, side)) {
                    continue;
                }
                BlockPos next = pos.offset(side);
                if (!visited.contains(next)) {
                    frontier.add(next);
                }
            }
        }
        return handlers;
    }

    /** A windowed pipe only carries along its own axis, a plain one carries any way. */
    private static boolean canLeave(IBlockState state, EnumFacing side) {
        return !(state.getBlock() instanceof GlassFluidPipeBlock)
            || state.getValue(GlassFluidPipeBlock.AXIS) == side.getAxis();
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

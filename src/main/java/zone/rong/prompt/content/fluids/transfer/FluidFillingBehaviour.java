/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.transfer;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import zone.rong.prompt.content.fluids.FluidBlocks;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

public class FluidFillingBehaviour extends FluidManipulationBehaviour {

    public static final BehaviourType<FluidFillingBehaviour> TYPE = new BehaviourType<>();

    private enum Space {
        FILLABLE, FILLED, BLOCKING
    }

    /** Lowest first, then nearest. */
    private final PriorityQueue<Entry> queue = new PriorityQueue<>(this.emptyingOrder().reversed());

    private final Deque<Entry> infinityFrontier = new ArrayDeque<>();
    private final Set<BlockPos> infinityVisited = new HashSet<>();

    public FluidFillingBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
        this.revalidateIn = 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isRemote) {
            return;
        }
        if (!this.infinityFrontier.isEmpty() && this.rootPos != null) {
            Fluid fluid = FluidBlocks.fluidOf(this.getWorld().getBlockState(this.rootPos));
            if (fluid != null) {
                this.continueValidation(fluid);
            }
        }
        if (this.revalidateIn > 0) {
            this.revalidateIn--;
        }
    }

    private void continueValidation(Fluid fluid) {
        try {
            this.search(fluid, this.infinityFrontier, this.infinityVisited,
                (pos, distance) -> this.infinityFrontier.add(new Entry(pos, distance)), true);
        } catch (ChunkNotLoadedException e) {
            this.infinityFrontier.clear();
            this.infinityVisited.clear();
            this.setLongValidationTimer();
            return;
        }

        int threshold = FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD;
        if (this.infinityVisited.size() >= threshold && threshold != -1 && !FluidsConfig.FILL_INFINITE) {
            if (!this.infinite) {
                this.reset();
                this.infinite = true;
                this.blockEntity.sendData();
            }
            this.infinityFrontier.clear();
            this.setLongValidationTimer();
            return;
        }
        if (!this.infinityFrontier.isEmpty()) {
            return;
        }
        if (this.infinite) {
            this.reset();
            return;
        }
        this.infinityVisited.clear();
    }

    /** Puts a source in the lowest, nearest gap of the body the hose ends in. */
    public boolean tryDeposit(Fluid fluid, BlockPos root, boolean simulate) {
        if (!root.equals(this.rootPos)) {
            this.reset();
            this.rootPos = root;
            this.queue.add(new Entry(root, 0));
            this.affect(root);
            return false;
        }
        if (this.counterpartActed) {
            this.counterpartActed = false;
            this.softReset(root);
            return false;
        }
        if (this.revalidateIn == 0) {
            this.infinityFrontier.clear();
            this.infinityVisited.clear();
            this.infinityFrontier.add(new Entry(root, 0));
            this.softReset(root);
        }

        World world = this.getWorld();
        double range = (double) FluidsConfig.HOSE_PULLEY_RANGE * FluidsConfig.HOSE_PULLEY_RANGE;
        int threshold = FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD;
        boolean evaporates = world.provider.doesWaterVaporize()
            && fluid.doesVaporize(new FluidStack(fluid, Fluid.BUCKET_VOLUME));
        boolean places = FluidsConfig.FILL_PLACES_SOURCES;

        if (!FluidsConfig.FILL_INFINITE && this.infinite || evaporates || !places) {
            if (FluidBlocks.fluidOf(world.getBlockState(root)) != fluid && !evaporates && places) {
                return false;
            }
            if (simulate) {
                return true;
            }
            FluidBlocks.playSound(world, root, fluid, false);
            if (evaporates) {
                FluidBlocks.fizz(world, root);
            } else if (!places) {
                this.blockEntity.award(AllAdvancements.HOSE_PULLEY);
            }
            return true;
        }

        boolean success = false;
        for (int i = 0; !success && !this.queue.isEmpty() && i < 1024; i++) {
            Entry entry = this.queue.peek();
            BlockPos current = entry.pos();
            if (this.visited.contains(current)) {
                this.queue.poll();
                continue;
            }
            if (!simulate) {
                this.visited.add(current);
            }
            if (this.visited.size() >= threshold && threshold != -1) {
                this.infinite = true;
                if (!FluidsConfig.FILL_INFINITE) {
                    this.visited.clear();
                    this.queue.clear();
                    return false;
                }
            }

            Space space = this.spaceAt(world, current, fluid);
            if (space == Space.BLOCKING) {
                continue;
            }
            if (space == Space.FILLABLE) {
                success = true;
                if (!simulate) {
                    FluidBlocks.playSound(world, current, fluid, false);
                    IBlockState state = world.getBlockState(current);
                    if (FluidBlocks.fluidOf(state) == null) {
                        state.getBlock().dropBlockAsItem(world, current, state, 0);
                    }
                    world.setBlockState(current, fluid.getBlock().getDefaultState(), 18);
                    this.affect(current);
                }
            }
            if (simulate && success) {
                return true;
            }

            this.visited.add(current);
            this.queue.poll();
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side == EnumFacing.UP) {
                    continue;
                }
                BlockPos next = current.offset(side);
                if (!this.visited.contains(next) && next.distanceSq(this.rootPos) <= range
                    && this.spaceAt(world, next, fluid) != Space.BLOCKING) {
                    this.queue.add(new Entry(next, entry.distance() + 1));
                }
            }
        }
        if (!simulate && success) {
            this.blockEntity.award(AllAdvancements.HOSE_PULLEY);
        }
        return success;
    }

    private void softReset(BlockPos root) {
        this.visited.clear();
        this.queue.clear();
        this.queue.add(new Entry(root, 0));
        this.infinite = false;
        this.setValidationTimer();
        this.blockEntity.sendData();
    }

    private Space spaceAt(World world, BlockPos pos, Fluid fluid) {
        IBlockState state = world.getBlockState(pos);
        Fluid present = FluidBlocks.fluidOf(state);
        if (present != null) {
            return !FluidBlocks.isSource(state) ? Space.FILLABLE
                : present == fluid ? Space.FILLED : Space.BLOCKING;
        }
        Block block = state.getBlock();
        if (block == Blocks.LADDER || block == Blocks.REEDS || block == Blocks.PORTAL
            || block == Blocks.END_PORTAL || block == Blocks.END_GATEWAY || block == Blocks.STRUCTURE_VOID
            || block instanceof BlockDoor || block instanceof BlockSign) {
            return Space.BLOCKING;
        }
        return state.getMaterial().blocksMovement() ? Space.BLOCKING : Space.FILLABLE;
    }

    @Override
    public void reset() {
        super.reset();
        this.queue.clear();
        this.infinityFrontier.clear();
        this.infinityVisited.clear();
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}

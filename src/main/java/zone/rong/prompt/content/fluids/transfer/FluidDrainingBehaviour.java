/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.transfer;

import net.minecraftforge.fluids.FluidRegistry;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import zone.rong.prompt.content.fluids.FluidBlocks;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

public class FluidDrainingBehaviour extends FluidManipulationBehaviour {

    public static final BehaviourType<FluidDrainingBehaviour> TYPE = new BehaviourType<>();

    private @Nullable Fluid fluid;

    private final PriorityQueue<Entry> queue = new PriorityQueue<>(this.emptyingOrder());
    private Set<BlockPos> validationSet = new HashSet<>();
    private boolean valid;

    private final Deque<Entry> validationFrontier = new ArrayDeque<>();
    private final Set<BlockPos> validationVisited = new HashSet<>();
    private Set<BlockPos> newValidationSet = new HashSet<>();

    public FluidDrainingBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    /** A bucket of what the next pull would take, or null. */
    public @Nullable FluidStack getDrainableFluid(BlockPos root) {
        return this.fluid == null || !this.frontier.isEmpty() || !this.pullNext(root, true)
            ? null : new FluidStack(this.fluid, Fluid.BUCKET_VOLUME);
    }

    /** Takes the next block of the body the hose ends in. */
    public boolean pullNext(BlockPos root, boolean simulate) {
        if (!this.frontier.isEmpty()) {
            return false;
        }
        if (!root.equals(this.rootPos)) {
            this.rebuildContext(root);
            return false;
        }
        if (this.counterpartActed) {
            this.counterpartActed = false;
            this.softReset(root);
            return false;
        }
        if (!this.queue.isEmpty() && !this.valid) {
            this.rebuildContext(root);
            return false;
        }
        if (this.validationFrontier.isEmpty() && !this.queue.isEmpty() && !simulate
            && this.revalidateIn == 0) {
            this.validationVisited.clear();
            this.newValidationSet.clear();
            this.validationFrontier.add(new Entry(root, 0));
            this.setValidationTimer();
        }

        World world = this.getWorld();
        if (this.infinite) {
            this.blockEntity.award(AllAdvancements.HOSE_PULLEY);
            if (this.fluid == FluidRegistry.LAVA) {
                this.blockEntity.award(AllAdvancements.HOSE_PULLEY_LAVA);
            }
            FluidBlocks.playSound(world, root, this.fluid, true);
            return true;
        }

        while (!this.queue.isEmpty()) {
            BlockPos current = this.queue.peek().pos();
            IBlockState state = world.getBlockState(current);
            Fluid found = FluidBlocks.fluidOf(state);
            if (found != null && !FluidBlocks.isSource(state)) {
                this.affect(current);
                world.setBlockState(current, Blocks.AIR.getDefaultState(), 18);
                this.skip(world);
                continue;
            }
            if (this.fluid == null) {
                this.fluid = found;
            }
            if (found == null || found != this.fluid) {
                this.skip(world);
                continue;
            }
            if (simulate) {
                return true;
            }

            FluidBlocks.playSound(world, current, found, true);
            world.setBlockState(current, Blocks.AIR.getDefaultState(), 18);
            this.affect(current);
            this.queue.poll();
            if (this.queue.isEmpty()) {
                this.valid = this.checkValid(world, this.rootPos);
                this.reset();
            } else if (!this.validationSet.contains(current)) {
                this.reset();
            }
            return true;
        }

        if (this.rootPos != null && this.valid) {
            this.rebuildContext(root);
        }
        return false;
    }

    private void skip(World world) {
        this.queue.poll();
        if (this.queue.isEmpty()) {
            this.valid = this.checkValid(world, this.rootPos);
            this.reset();
        }
    }

    private void softReset(BlockPos root) {
        this.queue.clear();
        this.validationSet.clear();
        this.newValidationSet.clear();
        this.validationFrontier.clear();
        this.validationVisited.clear();
        this.visited.clear();
        this.infinite = false;
        this.setValidationTimer();
        this.frontier.add(new Entry(root, 0));
        this.blockEntity.sendData();
    }

    /** Whether there is a source somewhere up the fall the hose stands in. */
    private boolean checkValid(World world, BlockPos root) {
        BlockPos current = root;
        for (int timeout = 1000; timeout > 0 && !root.equals(this.getPos()); timeout--) {
            IBlockState state = world.getBlockState(current);
            if (FluidBlocks.fluidOf(state) == null) {
                return false;
            }
            if (FluidBlocks.isSource(state)) {
                return true;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                IBlockState beside = world.getBlockState(current.offset(side));
                if (FluidBlocks.fluidOf(beside) != null && FluidBlocks.isSource(beside)) {
                    return true;
                }
            }
            current = current.up();
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isRemote) {
            return;
        }
        if (this.rootPos != null) {
            this.valid = this.checkValid(this.getWorld(), this.rootPos);
        }
        if (!this.frontier.isEmpty()) {
            this.continueSearch();
        } else if (!this.validationFrontier.isEmpty()) {
            this.continueValidation();
        } else if (this.revalidateIn > 0) {
            this.revalidateIn--;
        }
    }

    private void rebuildContext(BlockPos root) {
        this.reset();
        this.rootPos = root;
        this.affect(root);
        if (this.valid) {
            this.frontier.add(new Entry(root, 0));
        }
    }

    private void continueSearch() {
        try {
            this.fluid = this.search(this.fluid, this.frontier, this.visited, (pos, distance) -> {
                this.queue.add(new Entry(pos, distance));
                this.validationSet.add(pos);
            }, false);
        } catch (ChunkNotLoadedException e) {
            this.blockEntity.sendData();
            this.frontier.clear();
            this.visited.clear();
        }

        if (this.visited.size() >= FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD
            && canDrainInfinitely(this.fluid) && !this.queue.isEmpty()) {
            this.infinite = true;
            Entry first = this.queue.peek();
            this.frontier.clear();
            this.visited.clear();
            this.queue.clear();
            this.queue.add(new Entry(first.pos(), 0));
            this.blockEntity.sendData();
            return;
        }
        if (this.frontier.isEmpty()) {
            this.blockEntity.sendData();
            this.visited.clear();
        }
    }

    private void continueValidation() {
        try {
            this.search(this.fluid, this.validationFrontier, this.validationVisited,
                (pos, distance) -> this.newValidationSet.add(pos), false);
        } catch (ChunkNotLoadedException e) {
            this.validationFrontier.clear();
            this.validationVisited.clear();
            this.setLongValidationTimer();
            return;
        }

        if (this.validationVisited.size() >= FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD
            && canDrainInfinitely(this.fluid)) {
            if (!this.infinite) {
                this.reset();
            }
            this.validationFrontier.clear();
            this.setLongValidationTimer();
            return;
        }
        if (!this.validationFrontier.isEmpty()) {
            return;
        }
        if (this.infinite) {
            this.reset();
            return;
        }
        this.validationSet = this.newValidationSet;
        this.newValidationSet = new HashSet<>();
        this.validationVisited.clear();
    }

    @Override
    public void reset() {
        super.reset();
        this.fluid = null;
        this.rootPos = null;
        this.queue.clear();
        this.validationSet.clear();
        this.newValidationSet.clear();
        this.validationFrontier.clear();
        this.validationVisited.clear();
        this.blockEntity.sendData();
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (!clientPacket && this.affectedFrom != null && this.rootPos != null) {
            this.frontier.add(new Entry(this.rootPos, 0));
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.transfer;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ObjIntConsumer;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;

import zone.rong.prompt.content.fluids.FluidBlocks;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/** Finds the body of fluid a hose reaches, a slice a tick. */
public abstract class FluidManipulationBehaviour extends BlockEntityBehaviour {

    private static final int SEARCHED_PER_TICK = 1024;

    record Entry(BlockPos pos, int distance) {}

    static final class ChunkNotLoadedException extends Exception {}

    @Nullable BlockPos rootPos;
    boolean infinite;
    boolean counterpartActed;
    int revalidateIn;

    /** The corners of everything touched, woken up once the work is dropped. */
    @Nullable BlockPos affectedFrom;
    @Nullable BlockPos affectedTo;

    final Deque<Entry> frontier = new ArrayDeque<>();
    final Set<BlockPos> visited = new HashSet<>();

    FluidManipulationBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
        this.setValidationTimer();
    }

    public boolean isInfinite() {
        return this.infinite;
    }

    public void counterpartActed() {
        this.counterpartActed = true;
    }

    void setValidationTimer() {
        this.revalidateIn = validationTimer();
    }

    void setLongValidationTimer() {
        this.revalidateIn = validationTimer() * 2;
    }

    private static int validationTimer() {
        return Math.max(160, FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD / SEARCHED_PER_TICK + 1);
    }

    public void reset() {
        if (this.affectedFrom != null && !this.getWorld().isRemote) {
            World world = this.getWorld();
            for (BlockPos pos : BlockPos.getAllInBox(this.affectedFrom.add(-1, -1, -1),
                this.affectedTo.add(1, 1, 1))) {
                if (world.isBlockLoaded(pos)) {
                    FluidBlocks.wake(world, pos);
                }
            }
        }
        this.affectedFrom = null;
        this.affectedTo = null;
        this.setValidationTimer();
        this.frontier.clear();
        this.visited.clear();
        this.infinite = false;
    }

    @Override
    public void destroy() {
        this.reset();
        super.destroy();
    }

    void affect(BlockPos pos) {
        if (this.affectedFrom == null) {
            this.affectedFrom = pos;
            this.affectedTo = pos;
            return;
        }
        this.affectedFrom = new BlockPos(Math.min(this.affectedFrom.getX(), pos.getX()),
            Math.min(this.affectedFrom.getY(), pos.getY()), Math.min(this.affectedFrom.getZ(), pos.getZ()));
        this.affectedTo = new BlockPos(Math.max(this.affectedTo.getX(), pos.getX()),
            Math.max(this.affectedTo.getY(), pos.getY()), Math.max(this.affectedTo.getZ(), pos.getZ()));
    }

    /** Highest first, then farthest, which is the order a body empties in. */
    Comparator<Entry> emptyingOrder() {
        return Comparator.<Entry>comparingInt(entry -> -entry.pos().getY())
            .thenComparingInt(entry -> -entry.distance())
            .thenComparingDouble(entry -> -entry.pos().distanceSq(this.rootPos));
    }

    /**
     * Walks outwards through one kind of fluid, stopping once there is enough of it to be endless.
     *
     * @return the fluid walked, which the first block decides when none is given
     */
    @Nullable Fluid search(@Nullable Fluid fluid, Deque<Entry> frontier, Set<BlockPos> visited,
                           ObjIntConsumer<BlockPos> add, boolean downward) throws ChunkNotLoadedException {
        World world = this.getWorld();
        double range = (double) FluidsConfig.HOSE_PULLEY_RANGE * FluidsConfig.HOSE_PULLEY_RANGE;
        for (int i = 0; i < SEARCHED_PER_TICK && !frontier.isEmpty()
            && (visited.size() <= FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD || !canDrainInfinitely(fluid)); i++) {
            Entry entry = frontier.poll();
            BlockPos current = entry.pos();
            if (!visited.add(current)) {
                continue;
            }
            if (!world.isBlockLoaded(current)) {
                throw new ChunkNotLoadedException();
            }
            Fluid found = FluidBlocks.fluidOf(world.getBlockState(current));
            if (found == null) {
                continue;
            }
            if (fluid == null) {
                fluid = found;
            }
            if (found != fluid) {
                continue;
            }
            add.accept(current, entry.distance());

            for (EnumFacing side : EnumFacing.VALUES) {
                if (!downward && side == EnumFacing.DOWN) {
                    continue;
                }
                BlockPos next = current.offset(side);
                if (!world.isBlockLoaded(next)) {
                    throw new ChunkNotLoadedException();
                }
                if (visited.contains(next) || next.distanceSq(this.rootPos) > range) {
                    continue;
                }
                IBlockState state = world.getBlockState(next);
                if (FluidBlocks.fluidOf(state) == null) {
                    continue;
                }
                // Flowing fluid overhead only counts when it falls down the hose's own column.
                if (side == EnumFacing.UP && !FluidBlocks.isSource(state)
                    && (next.getX() != this.rootPos.getX() || next.getZ() != this.rootPos.getZ())) {
                    continue;
                }
                frontier.add(new Entry(next, entry.distance() + 1));
            }
        }
        return fluid;
    }

    static boolean canDrainInfinitely(@Nullable Fluid fluid) {
        return fluid != null && FluidsConfig.HOSE_PULLEY_BLOCK_THRESHOLD != -1
            && List.of(FluidsConfig.BOTTOMLESS_FLUIDS).contains(fluid.getName());
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        String key = this.getClass().getSimpleName();
        NBTTagCompound data = new NBTTagCompound();
        if (this.rootPos != null) {
            data.setLong("Root", this.rootPos.toLong());
        }
        if (this.affectedFrom != null) {
            data.setLong("From", this.affectedFrom.toLong());
            data.setLong("To", this.affectedTo.toLong());
        }
        data.setBoolean("Infinite", this.infinite);
        tag.setTag(key, data);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound data = tag.getCompoundTag(this.getClass().getSimpleName());
        this.infinite = data.getBoolean("Infinite");
        this.rootPos = data.hasKey("Root") ? BlockPos.fromLong(data.getLong("Root")) : null;
        this.affectedFrom = data.hasKey("From") ? BlockPos.fromLong(data.getLong("From")) : null;
        this.affectedTo = data.hasKey("To") ? BlockPos.fromLong(data.getLong("To")) : null;
    }
}

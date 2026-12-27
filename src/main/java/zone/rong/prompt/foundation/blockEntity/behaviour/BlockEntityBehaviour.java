/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/**
 * A slice of behaviour attached to a {@link SmartBlockEntity}, with its own ticking and its own
 * share of the block entity's NBT.
 *
 * <p>Composing behaviours rather than extending a block entity is what lets Create share things
 * like filtering, scroll values and inventories across unrelated machines.
 */
public abstract class BlockEntityBehaviour {

    public SmartBlockEntity blockEntity;

    private int lazyTickRate;
    private int lazyTickCounter;

    protected BlockEntityBehaviour(SmartBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
        this.setLazyTickRate(10);
    }

    public static <T extends BlockEntityBehaviour> T get(IBlockAccess world, BlockPos pos,
                                                         BehaviourType<T> type) {
        return get(world.getTileEntity(pos), type);
    }

    public static <T extends BlockEntityBehaviour> T get(TileEntity blockEntity, BehaviourType<T> type) {
        return blockEntity instanceof SmartBlockEntity smart ? smart.getBehaviour(type) : null;
    }

    public abstract BehaviourType<?> getType();

    public void initialize() {}

    public void tick() {
        if (this.lazyTickCounter-- <= 0) {
            this.lazyTickCounter = this.lazyTickRate;
            this.lazyTick();
        }
    }

    public void read(NBTTagCompound tag, boolean clientPacket) {}

    public void write(NBTTagCompound tag, boolean clientPacket) {}

    /** Writes what a printed copy may take over. Nothing that holds or stands for items belongs here. */
    public void writeSafe(NBTTagCompound tag) {}

    public void onBlockChanged(IBlockState oldState) {}

    public void onNeighborChanged(BlockPos neighborPos) {}

    /**
     * The block is gone or the chunk is unloading. Release anything held outside this object.
     */
    public void unload() {}

    /**
     * The block was broken. Drop anything that should drop.
     */
    public void destroy() {}

    public void lazyTick() {}

    public void setLazyTickRate(int rate) {
        this.lazyTickRate = rate;
        this.lazyTickCounter = rate;
    }

    public BlockPos getPos() {
        return this.blockEntity.getPos();
    }

    public World getWorld() {
        return this.blockEntity.getWorld();
    }
}

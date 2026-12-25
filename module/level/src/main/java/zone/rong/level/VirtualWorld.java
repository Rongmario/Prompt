/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import java.util.concurrent.atomic.AtomicLong;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A world whose blocks come from a {@link BlockStore} rather than from chunks.
 *
 * <p>Create, Catnip and Ponder between them carry eleven world wrappers, and every one of them is
 * the same few decisions made differently: where blocks come from, what a miss means, and where
 * light comes from. Those are the three constructor arguments here.
 *
 * <p>What this class does not do is render. {@link SectionedBlockStore#forEachSection} is the whole
 * render-facing surface, and nothing in this module names a quad, a buffer or a vertex format.
 */
public class VirtualWorld extends DelegatingWorld {

    private static final AtomicLong IDS = new AtomicLong();

    protected final BlockStore store;
    protected final ReadThrough readThrough;

    protected LightSource light;

    private final long id = IDS.incrementAndGet();

    public VirtualWorld(World delegate, BlockStore store, ReadThrough readThrough,
                        LightSource light) {
        super(delegate);
        this.store = store;
        this.readThrough = readThrough;
        this.light = light;
    }

    /**
     * Unique for this world's lifetime. A renderer caches uploaded geometry against this, the
     * section, and {@link BlockStore#revision}.
     */
    public long getId() {
        return this.id;
    }

    public BlockStore getStore() {
        return this.store;
    }

    public LightSource getLight() {
        return this.light;
    }

    public void setLight(LightSource light) {
        this.light = light;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        IBlockState state = this.store.getState(pos);
        return state != null ? state : this.readThrough.miss(this.world, pos);
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return this.getBlockState(pos).getBlock() == Blocks.AIR;
    }

    @Override
    public @Nullable TileEntity getTileEntity(BlockPos pos) {
        TileEntity tile = this.store.getTile(pos);
        if (tile != null) {
            return tile;
        }
        return this.readThrough == ReadThrough.DELEGATE ? this.world.getTileEntity(pos) : null;
    }

    @Override
    public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
        return this.store.setState(pos, state);
    }

    @Override
    public void setTileEntity(BlockPos pos, @Nullable TileEntity tile) {
        if (tile != null) {
            tile.setWorld(this);
            tile.setPos(pos);
        }
        this.store.setTile(pos, tile);
    }

    @Override
    public void removeTileEntity(BlockPos pos) {
        this.store.setTile(pos, null);
    }

    @Override
    public int getCombinedLight(BlockPos pos, int minimum) {
        int packed = this.light.packedLight(pos);
        int block = packed >> 4 & 0xF;
        return block < minimum ? (packed & ~0xF0) | minimum << 4 : packed;
    }

    /** A virtual world has no world to spawn into, so nothing is spawned. */
    @Override
    public boolean spawnEntity(Entity entity) {
        return false;
    }
}

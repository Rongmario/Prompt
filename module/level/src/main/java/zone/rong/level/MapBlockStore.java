/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/**
 * A store for a handful of positions: a ray trace against one hypothetical block, a simulated
 * placement, a single-block overlay.
 *
 * <p>Anything that will be rendered wants {@link SectionedBlockStore} instead.
 */
public class MapBlockStore implements BlockStore {

    private final Map<BlockPos, IBlockState> states = new HashMap<>();
    private final Map<BlockPos, TileEntity> tiles = new HashMap<>();

    private int revision;

    @Override
    public @Nullable IBlockState getState(BlockPos pos) {
        return this.states.get(pos);
    }

    @Override
    public @Nullable TileEntity getTile(BlockPos pos) {
        return this.tiles.get(pos);
    }

    @Override
    public boolean setState(BlockPos pos, IBlockState state) {
        IBlockState previous = this.states.put(pos.toImmutable(), state);
        if (previous == state) {
            return false;
        }
        this.revision++;
        return true;
    }

    @Override
    public void setTile(BlockPos pos, @Nullable TileEntity tile) {
        if (tile == null) {
            this.tiles.remove(pos);
        } else {
            this.tiles.put(pos.toImmutable(), tile);
        }
    }

    @Override
    public Collection<TileEntity> tiles() {
        return this.tiles.values();
    }

    @Override
    public void forEachBlock(BlockVisitor visitor) {
        this.states.forEach(visitor::visit);
    }

    @Override
    public void clear() {
        this.states.clear();
        this.tiles.clear();
        this.revision++;
    }

    @Override
    public boolean isEmpty() {
        return this.states.isEmpty();
    }

    @Override
    public int revision(BlockPos pos) {
        return this.revision;
    }
}

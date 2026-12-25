/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import java.util.Collection;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/**
 * Where a {@link VirtualWorld} keeps its blocks.
 *
 * <p>Two implementations, picked by density rather than by purpose. {@link MapBlockStore} for a
 * handful of positions, {@link SectionedBlockStore} for anything that will be rendered.
 */
public interface BlockStore {

    /**
     * The state at a position, or {@code null} if this store holds nothing there. The world, not
     * the store, decides what a miss means.
     */
    @Nullable IBlockState getState(BlockPos pos);

    @Nullable TileEntity getTile(BlockPos pos);

    /** @return whether the state changed */
    boolean setState(BlockPos pos, IBlockState state);

    void setTile(BlockPos pos, @Nullable TileEntity tile);

    Collection<TileEntity> tiles();

    void forEachBlock(BlockVisitor visitor);

    void clear();

    boolean isEmpty();

    /**
     * A counter bumped on every write that lands near {@code pos}, where near means the same
     * 16-cube for a store that has them and the whole store for one that does not.
     *
     * <p>A renderer caches uploaded geometry against the owning world's
     * {@link VirtualWorld#getId() id}, the section, and this. A structure that moves but does not
     * change then rebuilds nothing. Without it the only correct behaviour is to rebuild every
     * frame.
     */
    int revision(BlockPos pos);

    @FunctionalInterface
    interface BlockVisitor {

        void visit(BlockPos pos, IBlockState state);
    }
}

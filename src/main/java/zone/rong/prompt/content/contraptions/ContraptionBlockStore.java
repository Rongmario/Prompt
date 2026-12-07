/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import java.util.Collection;
import java.util.Collections;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import zone.rong.level.BlockStore;

/**
 * Reads a {@link Contraption}'s captured blocks as a {@link BlockStore}, so a
 * {@link zone.rong.level.VirtualWorld} can be put over them.
 *
 * <p>Map backed rather than sectioned, because what asks through this is collision: a scattering of
 * position lookups, not a sweep. Rendering wants a sectioned copy instead, built once at assembly.
 *
 * <p>Block entities read as absent. The capture keeps their data as NBT rather than as live
 * instances, and nothing before stage 7b has anywhere to put instantiated ones.
 */
public class ContraptionBlockStore implements BlockStore {

    private final Contraption contraption;

    public ContraptionBlockStore(Contraption contraption) {
        this.contraption = contraption;
    }

    @Override
    public @Nullable IBlockState getState(BlockPos pos) {
        StructureBlockInfo info = this.contraption.getBlocks().get(pos);
        return info == null ? null : info.state();
    }

    @Override
    public @Nullable TileEntity getTile(BlockPos pos) {
        return null;
    }

    @Override
    public boolean setState(BlockPos pos, IBlockState state) {
        StructureBlockInfo previous = this.contraption.getBlocks().get(pos);
        if (previous != null && previous.state() == state) {
            return false;
        }
        this.contraption.getBlocks().put(pos.toImmutable(),
            new StructureBlockInfo(pos.toImmutable(), state,
                previous == null ? null : previous.nbt()));
        this.contraption.bumpRevision();
        return true;
    }

    @Override
    public void setTile(BlockPos pos, @Nullable TileEntity tile) {
        throw new UnsupportedOperationException(
            "A contraption keeps block entity data as NBT, so it has no instance to hold");
    }

    @Override
    public Collection<TileEntity> tiles() {
        return Collections.emptyList();
    }

    @Override
    public void forEachBlock(BlockVisitor visitor) {
        this.contraption.getBlocks().forEach((pos, info) -> visitor.visit(pos, info.state()));
    }

    @Override
    public void clear() {
        this.contraption.getBlocks().clear();
        this.contraption.bumpRevision();
    }

    @Override
    public boolean isEmpty() {
        return this.contraption.getBlocks().isEmpty();
    }

    @Override
    public int revision(BlockPos pos) {
        return this.contraption.getRevision();
    }
}

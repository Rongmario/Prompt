/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/**
 * A store holding one {@code char[4096]} of state ids per 16-cube, which is the layout 1.12.2's own
 * {@code ExtendedBlockStorage} uses and the layout a mesh builder wants to read.
 *
 * <p>A hash map of positions would be shorter. It would also cost a pointer chase per block on
 * every rebuild, and it cannot be handed to anything that works in sections.
 */
public class SectionedBlockStore implements BlockStore {

    private static final char AIR = (char) Block.getStateId(Blocks.AIR.getDefaultState());
    private static final int SECTION_VOLUME = 16 * 16 * 16;

    private final Long2ObjectMap<Section> sections = new Long2ObjectOpenHashMap<>();
    private final Map<BlockPos, TileEntity> tiles = new HashMap<>();

    public static long sectionKey(BlockPos pos) {
        return sectionKey(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
    }

    public static long sectionKey(int sectionX, int sectionY, int sectionZ) {
        return (long) (sectionX & 0x1FFFFF) << 42 | (long) (sectionY & 0xFFFFF) << 22
            | sectionZ & 0x1FFFFFL;
    }

    private static int indexIn(BlockPos pos) {
        return (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
    }

    @Override
    public @Nullable IBlockState getState(BlockPos pos) {
        Section section = this.sections.get(sectionKey(pos));
        if (section == null) {
            return null;
        }
        char id = section.states[indexIn(pos)];
        return id == AIR ? null : Block.getStateById(id);
    }

    @Override
    public @Nullable TileEntity getTile(BlockPos pos) {
        return this.tiles.get(pos);
    }

    @Override
    public boolean setState(BlockPos pos, IBlockState state) {
        char id = (char) Block.getStateId(state);
        long key = sectionKey(pos);
        Section section = this.sections.get(key);

        if (section == null) {
            if (id == AIR) {
                return false;
            }
            section = new Section();
            this.sections.put(key, section);
        }

        int index = indexIn(pos);
        char previous = section.states[index];
        if (previous == id) {
            return false;
        }

        section.states[index] = id;
        if (previous == AIR) {
            section.filled++;
        } else if (id == AIR) {
            section.filled--;
        }
        section.revision++;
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
        this.forEachSection((sectionX, sectionY, sectionZ, states) -> {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int index = 0; index < SECTION_VOLUME; index++) {
                char id = states[index];
                if (id == AIR) {
                    continue;
                }
                pos.setPos((sectionX << 4) + (index & 15), (sectionY << 4) + (index >> 8),
                    (sectionZ << 4) + (index >> 4 & 15));
                visitor.visit(pos, Block.getStateById(id));
            }
        });
    }

    /**
     * The render-facing surface. Whoever draws this store reads it here, in sections, and nothing
     * in this module knows what they do with it.
     */
    public void forEachSection(SectionVisitor visitor) {
        for (Long2ObjectMap.Entry<Section> entry : this.sections.long2ObjectEntrySet()) {
            Section section = entry.getValue();
            if (section.filled == 0) {
                continue;
            }
            long key = entry.getLongKey();
            visitor.visit((int) (key << 1 >> 43), (int) (key << 22 >> 44), (int) (key << 43 >> 43),
                section.states);
        }
    }

    @Override
    public void clear() {
        for (Section section : this.sections.values()) {
            section.revision++;
        }
        this.sections.clear();
        this.tiles.clear();
    }

    @Override
    public boolean isEmpty() {
        return this.sections.isEmpty();
    }

    @Override
    public int revision(BlockPos pos) {
        Section section = this.sections.get(sectionKey(pos));
        return section == null ? 0 : section.revision;
    }

    public int revision(int sectionX, int sectionY, int sectionZ) {
        Section section = this.sections.get(sectionKey(sectionX, sectionY, sectionZ));
        return section == null ? 0 : section.revision;
    }

    @FunctionalInterface
    public interface SectionVisitor {

        void visit(int sectionX, int sectionY, int sectionZ, char[] states);
    }

    private static final class Section {

        private final char[] states = new char[SECTION_VOLUME];

        private int filled;
        private int revision;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.Map;

import com.google.common.collect.ListMultimap;
import com.google.common.collect.MultimapBuilder;
import net.minecraft.block.BlockNote;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;

/**
 * The bells, note blocks and whistles of one carriage, in the order they stand along the train. A
 * train reaching its station plays them one after another, front to back.
 */
public class ArrivalSoundQueue {

    /** Where this carriage starts along the train. */
    public int offset;

    private final ListMultimap<Integer, BlockPos> sources = MultimapBuilder.treeKeys().arrayListValues().build();

    public static boolean isPlayable(IBlockState state) {
        return state.getBlock() instanceof AbstractBellBlock || state.getBlock() instanceof BlockNote
            || state.getBlock() instanceof WhistleBlock;
    }

    public void add(int along, BlockPos localPos) {
        this.sources.put(along, localPos);
    }

    public int size() {
        return this.sources.size();
    }

    public @Nullable Integer firstTick() {
        return this.sources.isEmpty() ? null : this.offset + this.sources.keySet().stream().findFirst().get();
    }

    public @Nullable Integer lastTick() {
        return this.sources.isEmpty() ? null
            : this.offset + this.sources.keySet().stream().reduce((first, second) -> second).get();
    }

    /** Plays what stands at {@code tick}, and says whether anything is still to come. */
    public boolean tick(Entity entity, Map<BlockPos, StructureBlockInfo> blocks, int tick, boolean backwards) {
        if (this.sources.isEmpty()) {
            return false;
        }
        for (BlockPos pos : this.sources.get(tick - this.offset)) {
            play(entity, blocks, pos);
        }
        return backwards ? tick > this.firstTick() : tick < this.lastTick();
    }

    /** Whether the first whistle is a deep one, and its semitones. Null without a whistle. */
    public @Nullable Whistle firstWhistle(Map<BlockPos, StructureBlockInfo> blocks) {
        for (BlockPos pos : this.sources.values()) {
            StructureBlockInfo info = blocks.get(pos);
            if (info != null && info.state().getBlock() instanceof WhistleBlock && info.nbt() != null) {
                WhistleBlock.WhistleSize size = WhistleBlock.WhistleSize.values()[info.nbt().getInteger("Size")];
                return new Whistle(size == WhistleBlock.WhistleSize.LARGE,
                    (size == WhistleBlock.WhistleSize.SMALL ? 12 : 0) - info.nbt().getInteger("Pitch"));
            }
        }
        return null;
    }

    private static void play(Entity entity, Map<BlockPos, StructureBlockInfo> blocks, BlockPos pos) {
        StructureBlockInfo info = blocks.get(pos);
        if (info == null) {
            return;
        }
        IBlockState state = info.state();
        if (state.getBlock() == AllBlocks.HAUNTED_BELL.get()) {
            play(entity, AllSoundEvents.HAUNTED_BELL_USE.getMainEvent(), 1);
        } else if (state.getBlock() instanceof AbstractBellBlock) {
            play(entity, AllSoundEvents.PECULIAR_BELL_USE.getMainEvent(), 1);
        } else if (state.getBlock() instanceof BlockNote && info.nbt() != null) {
            StructureBlockInfo below = blocks.get(pos.down());
            play(entity, instrument(below == null ? null : below.state()),
                (float) Math.pow(2, (info.nbt().getByte("note") - 12) / 12.0));
        } else if (state.getBlock() instanceof WhistleBlock && info.nbt() != null) {
            WhistleBlock.WhistleSize size = WhistleBlock.WhistleSize.values()[info.nbt().getInteger("Size")];
            int semitones = (size == WhistleBlock.WhistleSize.SMALL ? 12 : 0) - info.nbt().getInteger("Pitch");
            play(entity, (size == WhistleBlock.WhistleSize.LARGE ? AllSoundEvents.WHISTLE_TRAIN_LOW
                : AllSoundEvents.WHISTLE_TRAIN).getMainEvent(), (float) Math.pow(2, semitones / 12.0));
        }
    }

    /** What a note block on {@code below} sounds like, as the note block itself picks it. */
    private static SoundEvent instrument(@Nullable IBlockState below) {
        if (below == null) {
            return SoundEvents.BLOCK_NOTE_HARP;
        }
        if (below.getBlock() == Blocks.CLAY) {
            return SoundEvents.BLOCK_NOTE_FLUTE;
        }
        if (below.getBlock() == Blocks.GOLD_BLOCK) {
            return SoundEvents.BLOCK_NOTE_BELL;
        }
        if (below.getBlock() == Blocks.WOOL) {
            return SoundEvents.BLOCK_NOTE_GUITAR;
        }
        if (below.getBlock() == Blocks.PACKED_ICE) {
            return SoundEvents.BLOCK_NOTE_CHIME;
        }
        if (below.getBlock() == Blocks.BONE_BLOCK) {
            return SoundEvents.BLOCK_NOTE_XYLOPHONE;
        }
        Material material = below.getMaterial();
        if (material == Material.ROCK) {
            return SoundEvents.BLOCK_NOTE_BASEDRUM;
        }
        if (material == Material.SAND) {
            return SoundEvents.BLOCK_NOTE_SNARE;
        }
        if (material == Material.GLASS) {
            return SoundEvents.BLOCK_NOTE_HAT;
        }
        return material == Material.WOOD ? SoundEvents.BLOCK_NOTE_BASS : SoundEvents.BLOCK_NOTE_HARP;
    }

    /** Loud enough to carry five times as far as most sounds. */
    private static void play(Entity entity, SoundEvent sound, float pitch) {
        entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, sound, SoundCategory.NEUTRAL, 5, pitch);
    }

    public NBTTagCompound write() {
        NBTTagList list = new NBTTagList();
        this.sources.forEach((along, pos) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("Tick", along);
            entry.setLong("Pos", pos.toLong());
            list.appendTag(entry);
        });
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Offset", this.offset);
        tag.setTag("Sources", list);
        return tag;
    }

    public void read(NBTTagCompound tag) {
        this.offset = tag.getInteger("Offset");
        this.sources.clear();
        for (NBTBase base : tag.getTagList("Sources", 10)) {
            NBTTagCompound entry = (NBTTagCompound) base;
            this.add(entry.getInteger("Tick"), BlockPos.fromLong(entry.getLong("Pos")));
        }
    }

    public record Whistle(boolean low, int semitones) {}
}

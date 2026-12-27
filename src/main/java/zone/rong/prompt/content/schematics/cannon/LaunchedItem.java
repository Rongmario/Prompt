/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.schematics.PrintedEntity;
import zone.rong.prompt.content.schematics.SchematicPrinter;

/** Blocks on their way from a schematicannon to where they go. */
public final class LaunchedItem {

    public final BlockPos target;
    /** What the flight is shown as, empty when clearing with air. */
    public final ItemStack icon;
    public final List<StructureBlockInfo> blocks;
    /** The entity in flight, in place of blocks. */
    public final @Nullable NBTTagCompound entity;
    public final int totalTicks;
    public int ticksRemaining;

    private LaunchedItem(BlockPos target, ItemStack icon, List<StructureBlockInfo> blocks,
                         @Nullable NBTTagCompound entity, int total, int remaining) {
        this.entity = entity;
        this.target = target;
        this.icon = icon;
        this.blocks = blocks;
        this.totalTicks = total;
        this.ticksRemaining = remaining;
    }

    public LaunchedItem(BlockPos from, BlockPos target, ItemStack icon, List<StructureBlockInfo> blocks) {
        this(target, icon, blocks, null, ticksFor(from, target), ticksFor(from, target));
    }

    public LaunchedItem(BlockPos from, ItemStack icon, PrintedEntity entity) {
        this(entity.pos(), icon, List.of(), entity.data(), ticksFor(from, entity.pos()),
            ticksFor(from, entity.pos()));
    }

    private static int ticksFor(BlockPos from, BlockPos target) {
        return (int) Math.max(10, Math.sqrt(Math.sqrt(target.distanceSq(from))) * 4);
    }

    /** True once the server has put the blocks down. */
    public boolean update(World world) {
        if (this.ticksRemaining > 0) {
            this.ticksRemaining--;
            return false;
        }
        if (world.isRemote) {
            return false;
        }
        if (this.entity != null) {
            PrintedEntity.spawn(world, this.entity);
        } else {
            SchematicPrinter.place(world, this.blocks);
        }
        return true;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Target", this.target.toLong());
        tag.setInteger("TotalTicks", this.totalTicks);
        tag.setInteger("TicksLeft", this.ticksRemaining);
        tag.setTag("Stack", this.icon.writeToNBT(new NBTTagCompound()));
        NBTTagList list = new NBTTagList();
        for (StructureBlockInfo info : this.blocks) {
            NBTTagCompound block = new NBTTagCompound();
            block.setLong("Pos", info.pos().toLong());
            block.setTag("State", NBTUtil.writeBlockState(new NBTTagCompound(), info.state()));
            if (info.nbt() != null) {
                block.setTag("Data", info.nbt());
            }
            list.appendTag(block);
        }
        tag.setTag("Blocks", list);
        if (this.entity != null) {
            tag.setTag("Entity", this.entity);
        }
        return tag;
    }

    public static LaunchedItem read(NBTTagCompound tag) {
        NBTTagList list = tag.getTagList("Blocks", Constants.NBT.TAG_COMPOUND);
        List<StructureBlockInfo> blocks = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound block = list.getCompoundTagAt(i);
            blocks.add(new StructureBlockInfo(BlockPos.fromLong(block.getLong("Pos")),
                NBTUtil.readBlockState(block.getCompoundTag("State")),
                block.hasKey("Data") ? block.getCompoundTag("Data") : null));
        }
        return new LaunchedItem(BlockPos.fromLong(tag.getLong("Target")),
            new ItemStack(tag.getCompoundTag("Stack")), blocks,
            tag.hasKey("Entity") ? tag.getCompoundTag("Entity") : null, tag.getInteger("TotalTicks"),
            tag.getInteger("TicksLeft"));
    }
}

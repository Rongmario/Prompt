/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.util.Constants;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;

/**
 * A saved structure, read from vanilla's structure format. Both the files 1.12.2 writes and the ones
 * modern versions write are understood.
 *
 * @param unknown the names of blocks with nothing to stand for them here, which are left out
 */
public record Schematic(BlockPos size, List<StructureBlockInfo> blocks, List<SavedEntity> entities,
                        Set<String> unknown) {

    /** The first data version whose block names come from after the flattening. */
    private static final int FLATTENED = 1519;

    public static Schematic read(NBTTagCompound root) {
        boolean modern = root.getInteger("DataVersion") >= FLATTENED;
        Set<String> unknown = new HashSet<>();

        NBTTagList palette = root.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        IBlockState[] states = new IBlockState[palette.tagCount()];
        for (int i = 0; i < states.length; i++) {
            NBTTagCompound entry = palette.getCompoundTagAt(i);
            states[i] = modern ? FlatteningRemap.resolve(entry.getString("Name"), entry.getCompoundTag("Properties"))
                : Block.REGISTRY.containsKey(new ResourceLocation(entry.getString("Name")))
                    ? NBTUtil.readBlockState(entry) : null;
            if (states[i] == null) {
                unknown.add(entry.getString("Name"));
            }
        }

        NBTTagList list = root.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        List<StructureBlockInfo> blocks = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int index = entry.getInteger("state");
            if (index < 0 || index >= states.length || states[index] == null) {
                continue;
            }
            NBTTagList pos = entry.getTagList("pos", Constants.NBT.TAG_INT);
            // Modern block entity data has another shape, so only this version's is kept.
            NBTTagCompound data = !modern && entry.hasKey("nbt") ? entry.getCompoundTag("nbt") : null;
            blocks.add(new StructureBlockInfo(
                new BlockPos(pos.getIntAt(0), pos.getIntAt(1), pos.getIntAt(2)), states[index], data));
        }

        NBTTagList size = root.getTagList("size", Constants.NBT.TAG_INT);
        return new Schematic(new BlockPos(size.getIntAt(0), size.getIntAt(1), size.getIntAt(2)), blocks,
            readEntities(root, modern), unknown);
    }

    private static List<SavedEntity> readEntities(NBTTagCompound root, boolean modern) {
        String glue = new ResourceLocation(Prompt.ID, "super_glue").toString();
        NBTTagList list = root.getTagList("entities", Constants.NBT.TAG_COMPOUND);
        List<SavedEntity> entities = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            NBTTagCompound data = entry.getCompoundTag("nbt");
            // Of modern entity data, only glue still has this version's shape.
            if (modern) {
                if (!data.getString("id").equals("create:super_glue")) {
                    continue;
                }
                data.setString("id", glue);
            }
            NBTTagList pos = entry.getTagList("pos", Constants.NBT.TAG_DOUBLE);
            NBTTagList blockPos = entry.getTagList("blockPos", Constants.NBT.TAG_INT);
            entities.add(new SavedEntity(new Vec3d(pos.getDoubleAt(0), pos.getDoubleAt(1), pos.getDoubleAt(2)),
                new BlockPos(blockPos.getIntAt(0), blockPos.getIntAt(1), blockPos.getIntAt(2)), data));
        }
        return entities;
    }

    /** An entity as the file has it, placed from the structure's first corner. */
    public record SavedEntity(Vec3d pos, BlockPos blockPos, NBTTagCompound data) {}
}

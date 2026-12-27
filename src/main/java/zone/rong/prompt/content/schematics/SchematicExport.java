/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.common.util.Constants;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;

/** Saves a box of the world as a structure file. */
public final class SchematicExport {

    private SchematicExport() {}

    /** Writes under the first name not yet taken. Null when the file could not be written. */
    public static @Nullable File save(File folder, String name, World world, BlockPos origin, BlockPos size) {
        String stem = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").replaceFirst("^\\.+", "");
        stem = stem.length() > SchematicFiles.MAX_NAME - 8 ? stem.substring(0, SchematicFiles.MAX_NAME - 8) : stem;
        File file = new File(folder, stem + ".nbt");
        for (int i = 1; file.exists(); i++) {
            file = new File(folder, stem + "_" + i + ".nbt");
        }
        return write(file, world, origin, size) ? file : null;
    }

    public static boolean write(File file, World world, BlockPos origin, BlockPos size) {
        Template template = new Template();
        // Air is left out, so what is already there stays. Structure voids ask for air.
        template.takeBlocksFromWorld(world, origin, size, true, Blocks.AIR);
        NBTTagCompound data = template.writeToNBT(new NBTTagCompound());
        NBTTagList palette = data.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        String structureVoid = Blocks.STRUCTURE_VOID.getRegistryName().toString();
        for (int i = 0; i < palette.tagCount(); i++) {
            NBTTagCompound entry = palette.getCompoundTagAt(i);
            if (entry.getString("Name").equals(structureVoid)) {
                entry.setString("Name", Blocks.AIR.getRegistryName().toString());
            }
        }
        saveEntities(data, world, origin, size);
        try {
            Files.createDirectories(file.getParentFile().toPath());
            try (OutputStream out = Files.newOutputStream(file.toPath())) {
                CompressedStreamTools.writeCompressed(data, out);
            }
            return true;
        } catch (IOException e) {
            Prompt.LOGGER.warn("Could not save the schematic {}", file, e);
            return false;
        }
    }

    /** Cuts glue down to the box, and notes which block each hanging entity hangs in. */
    private static void saveEntities(NBTTagCompound data, World world, BlockPos origin, BlockPos size) {
        String glue = EntityList.getKey(SuperGlueEntity.class).toString();
        NBTTagList saved = data.getTagList("entities", Constants.NBT.TAG_COMPOUND);
        NBTTagList kept = new NBTTagList();
        for (int i = 0; i < saved.tagCount(); i++) {
            NBTTagCompound entry = saved.getCompoundTagAt(i);
            NBTTagCompound entity = entry.getCompoundTag("nbt");
            if (entity.getString("id").equals(glue)) {
                continue;
            }
            // A wide sheet's middle can lie in another block than the one it hangs in.
            if (entity.hasKey("TileX")) {
                entry.setTag("blockPos", blockPos(new BlockPos(entity.getInteger("TileX"),
                    entity.getInteger("TileY"), entity.getInteger("TileZ")).subtract(origin)));
            }
            kept.appendTag(entry);
        }
        for (SuperGlueEntity cropped : SuperGlueEntity.collectCropped(world,
            new AxisAlignedBB(origin, origin.add(size)))) {
            NBTTagCompound entity = new NBTTagCompound();
            cropped.writeToNBTOptional(entity);
            Vec3d local = cropped.getPositionVector().subtract(origin.getX(), origin.getY(), origin.getZ());
            NBTTagList pos = new NBTTagList();
            pos.appendTag(new NBTTagDouble(local.x));
            pos.appendTag(new NBTTagDouble(local.y));
            pos.appendTag(new NBTTagDouble(local.z));
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag("pos", pos);
            entry.setTag("blockPos", blockPos(new BlockPos(local)));
            entry.setTag("nbt", entity);
            kept.appendTag(entry);
        }
        data.setTag("entities", kept);
    }

    private static NBTTagList blockPos(BlockPos pos) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagInt(pos.getX()));
        list.appendTag(new NBTTagInt(pos.getY()));
        list.appendTag(new NBTTagInt(pos.getZ()));
        return list;
    }
}

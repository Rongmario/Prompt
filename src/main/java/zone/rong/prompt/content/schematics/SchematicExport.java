/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.common.util.Constants;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.Prompt;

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
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.zip.GZIPInputStream;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.Prompt;

/**
 * Where schematic files live. A client keeps its own in {@code schematics}, and a server keeps what
 * each player uploaded in {@code schematics/uploaded/<player>}.
 */
public final class SchematicFiles {

    public static final String DIRECTORY = "schematics";
    public static final int MAX_NAME = 64;

    private SchematicFiles() {}

    /** Whether a name is a plain structure file name, with nothing that leads out of its folder. */
    public static boolean isFileName(String name) {
        return name.endsWith(".nbt") && name.length() <= MAX_NAME && isPlain(name);
    }

    private static boolean isPlain(String name) {
        return !name.isEmpty() && !name.startsWith(".")
            && name.chars().noneMatch(c -> c == '/' || c == '\\' || c == ':' || c < ' ');
    }

    public static @Nullable File uploads(MinecraftServer server, String owner) {
        return isPlain(owner) ? server.getFile(DIRECTORY + "/uploaded/" + owner) : null;
    }

    /** Null when the file is missing or is not a structure. */
    public static @Nullable Schematic load(File file) {
        try (DataInputStream stream = new DataInputStream(new BufferedInputStream(
            new GZIPInputStream(Files.newInputStream(file.toPath()))))) {
            return Schematic.read(CompressedStreamTools.read(stream, new NBTSizeTracker(1L << 29)));
        } catch (IOException | RuntimeException e) {
            Prompt.LOGGER.warn("Could not read the schematic {}", file, e);
            return null;
        }
    }
}

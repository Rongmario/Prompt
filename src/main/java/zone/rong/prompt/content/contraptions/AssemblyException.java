/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;

/**
 * Why a structure refused to assemble. Thrown during capture and shown back to the player by the
 * block that tried.
 *
 * <p>Create carries a translated component and an optional position. Prompt ships no lang file, so
 * the message is the reason's own plain text. See {@code docs/divergences.md}.
 */
public class AssemblyException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Set when the failure is about one block rather than the structure as a whole. */
    public @Nullable BlockPos position;

    public AssemblyException(String message) {
        super(message);
    }

    public static AssemblyException unmovableBlock(BlockPos pos, String blockName) {
        AssemblyException exception = new AssemblyException("Cannot move " + blockName);
        exception.position = pos;
        return exception;
    }

    public static AssemblyException structureTooLarge(int limit) {
        return new AssemblyException("Structure exceeds " + limit + " blocks");
    }

    public static AssemblyException unloadedChunk(BlockPos pos) {
        return new AssemblyException("Structure reaches into an unloaded chunk at " + pos)
            .withPosition(pos);
    }

    public static AssemblyException noPistonPoles() {
        return new AssemblyException("Piston has no poles to extend along");
    }

    public static AssemblyException tooManyPistonPoles() {
        return new AssemblyException("Piston has more poles than it can push");
    }

    public static AssemblyException notEnoughSails(int found) {
        return new AssemblyException("Not enough sail blocks: " + found);
    }

    public AssemblyException withPosition(BlockPos pos) {
        this.position = pos;
        return this;
    }

    public NBTTagCompound serialize() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Message", this.getMessage() == null ? "" : this.getMessage());
        if (this.position != null) {
            tag.setLong("Position", this.position.toLong());
        }
        return tag;
    }

    public static @Nullable AssemblyException deserialize(NBTTagCompound tag) {
        if (!tag.hasKey("Message")) {
            return null;
        }
        AssemblyException exception = new AssemblyException(tag.getString("Message"));
        if (tag.hasKey("Position")) {
            exception.position = BlockPos.fromLong(tag.getLong("Position"));
        }
        return exception;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** One graph, or the summary, as it now is. Compressed, because a large network is a large tag. */
public class RailwaySyncPacket extends PromptPacket {

    private UUID id = RailwaySync.SUMMARY;
    private @Nullable NBTTagCompound tag;

    public RailwaySyncPacket() {}

    public RailwaySyncPacket(UUID id, @Nullable NBTTagCompound tag) {
        this.id = id;
        this.tag = tag;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeUniqueId(this.id);
        buffer.writeBoolean(this.tag != null);
        if (this.tag == null) {
            return;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed(this.tag, bytes);
            buffer.writeByteArray(bytes.toByteArray());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.id = buffer.readUniqueId();
        if (!buffer.readBoolean()) {
            return;
        }
        try {
            this.tag = CompressedStreamTools.readCompressed(
                new ByteArrayInputStream(buffer.readByteArray()));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            RailwaySync.receive(this.id, this.tag);
        }
    }
}

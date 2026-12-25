/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.storage;

import java.io.IOException;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;

import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** What changed in the storages of a contraption that show their contents. */
public class MountedStorageSyncPacket extends PromptPacket {

    private int entityId;
    private NBTTagCompound storage;

    public MountedStorageSyncPacket() {}

    public MountedStorageSyncPacket(int entityId, NBTTagCompound storage) {
        this.entityId = entityId;
        this.storage = storage;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeCompoundTag(this.storage);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        try {
            this.storage = buffer.readCompoundTag();
        } catch (IOException e) {
            throw new IllegalStateException("Malformed mounted storage data", e);
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.storageChanged(this.entityId, this.storage);
    }
}

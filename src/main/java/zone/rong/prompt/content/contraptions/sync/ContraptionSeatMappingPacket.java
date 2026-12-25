/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import zone.rong.prompt.client.ContraptionPacketHandlers;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Tells clients who sits where on a structure. */
public class ContraptionSeatMappingPacket extends PromptPacket {

    private int entityId;
    private Map<UUID, Integer> mapping;

    public ContraptionSeatMappingPacket() {}

    public ContraptionSeatMappingPacket(int entityId, Map<UUID, Integer> mapping) {
        this.entityId = entityId;
        this.mapping = new HashMap<>(mapping);
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeVarInt(this.mapping.size());
        this.mapping.forEach((id, seat) -> {
            buffer.writeUniqueId(id);
            buffer.writeVarInt(seat);
        });
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.mapping = new HashMap<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            this.mapping.put(buffer.readUniqueId(), buffer.readVarInt());
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.seats(this.entityId, this.mapping);
    }
}

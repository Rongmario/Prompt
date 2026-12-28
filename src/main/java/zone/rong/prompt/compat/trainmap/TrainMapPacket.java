/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class TrainMapPacket extends PromptPacket {

    private Map<UUID, TrainMapEntry> trains = new HashMap<>();

    public TrainMapPacket() {}

    public TrainMapPacket(Map<UUID, TrainMapEntry> trains) {
        this.trains = trains;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.trains.size());
        this.trains.forEach((id, train) -> {
            buffer.writeUniqueId(id);
            train.write(buffer);
        });
    }

    @Override
    public void read(PacketBuffer buffer) {
        for (int i = buffer.readVarInt(); i > 0; i--) {
            this.trains.put(buffer.readUniqueId(), TrainMapEntry.read(buffer));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        TrainMapClient.receive(this.trains);
    }
}

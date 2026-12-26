/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class ElevatorFloorListPacket extends PromptPacket {

    private int entityId;
    private List<ElevatorContraption.Floor> floors;

    public ElevatorFloorListPacket() {}

    public ElevatorFloorListPacket(int entityId, List<ElevatorContraption.Floor> floors) {
        this.entityId = entityId;
        this.floors = floors;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeVarInt(this.floors.size());
        for (ElevatorContraption.Floor floor : this.floors) {
            buffer.writeVarInt(floor.y());
            buffer.writeString(floor.shortName());
            buffer.writeString(floor.longName());
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.floors = new ArrayList<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            this.floors.add(new ElevatorContraption.Floor(buffer.readVarInt(),
                buffer.readString(ElevatorContactEditPacket.SHORT_LENGTH),
                buffer.readString(ElevatorContactEditPacket.LONG_LENGTH)));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.floors(this.entityId, this.floors);
    }
}

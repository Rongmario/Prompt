/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.client.StationMapMarkers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Every station mark on every map. */
public class StationMapPacket extends PromptPacket {

    public record Entry(String map, byte x, byte y, String name) {}

    public final List<Entry> entries = new ArrayList<>();

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entries.size());
        for (Entry entry : this.entries) {
            buffer.writeString(entry.map);
            buffer.writeByte(entry.x);
            buffer.writeByte(entry.y);
            buffer.writeString(entry.name);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        for (int count = buffer.readVarInt(); count > 0; count--) {
            this.entries.add(new Entry(buffer.readString(64), buffer.readByte(), buffer.readByte(),
                buffer.readString(256)));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        StationMapMarkers.set(this.entries);
    }
}

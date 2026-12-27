/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import zone.rong.prompt.content.decoration.slidingDoor.DoorControl;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;

import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** How a station stands, which opens its screen or brings an open one up to date. */
public class StationScreenPacket extends PromptPacket {

    public BlockPos pos = BlockPos.ORIGIN;
    public String name = "";
    public boolean assembling;
    public int bogeys;
    public int length;
    /** Why the last assembly failed, as component JSON, or empty. */
    public String error = "";

    public boolean trainPresent;
    public String trainName = "";
    public String trainIcon = "";
    public int trainColor;

    /** Whether a schedule waits here for arriving trains. */
    public boolean autoSchedule;

    public DoorControl doorControl = DoorControl.ALL;

    /** Whether to open the screen, rather than only refresh one already open. */
    public boolean open;

    public StationScreenPacket() {}

    public static StationScreenPacket of(StationBlockEntity station, boolean open) {
        StationScreenPacket packet = new StationScreenPacket();
        packet.pos = station.getPos();
        packet.open = open;
        GlobalStation global = station.getStation();
        packet.autoSchedule = !station.autoSchedule.getStackInSlot(0).isEmpty();
        packet.doorControl = station.doorControls.mode;
        packet.name = global == null ? "" : global.name;
        packet.assembling = station.isAssembling();
        if (packet.assembling) {
            station.refreshAssemblyInfo();
            packet.bogeys = station.getBogeyCount();
            packet.length = station.getAssemblyLength();
            ITextComponent error = station.getLastException();
            packet.error = error == null ? "" : ITextComponent.Serializer.componentToJson(error);
        }
        Train train = global == null ? null : global.getPresentTrain();
        if (train != null) {
            packet.trainPresent = true;
            packet.trainName = train.name;
            packet.trainIcon = train.iconType.toString();
            packet.trainColor = train.mapColorIndex;
        }
        return packet;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeEnumValue(this.doorControl);
        buffer.writeBoolean(this.open);
        buffer.writeString(this.name);
        buffer.writeBoolean(this.assembling);
        buffer.writeVarInt(this.bogeys);
        buffer.writeVarInt(this.length);
        buffer.writeString(this.error);
        buffer.writeBoolean(this.trainPresent);
        buffer.writeString(this.trainName);
        buffer.writeString(this.trainIcon);
        buffer.writeVarInt(this.trainColor);
        buffer.writeBoolean(this.autoSchedule);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.doorControl = buffer.readEnumValue(DoorControl.class);
        this.open = buffer.readBoolean();
        this.name = buffer.readString(256);
        this.assembling = buffer.readBoolean();
        this.bogeys = buffer.readVarInt();
        this.length = buffer.readVarInt();
        this.error = buffer.readString(32767);
        this.trainPresent = buffer.readBoolean();
        this.trainName = buffer.readString(256);
        this.trainIcon = buffer.readString(256);
        this.trainColor = buffer.readVarInt();
        this.autoSchedule = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        StationScreens.update(this);
    }
}

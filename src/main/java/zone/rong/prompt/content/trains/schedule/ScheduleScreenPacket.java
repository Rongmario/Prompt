/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Opens the editor on the client, with the station names it can offer. */
public class ScheduleScreenPacket extends PromptPacket {

    private EnumHand hand = EnumHand.MAIN_HAND;
    private NBTTagCompound schedule = new NBTTagCompound();
    private List<String> stations = new ArrayList<>();

    public ScheduleScreenPacket() {}

    public ScheduleScreenPacket(EnumHand hand, Schedule schedule, List<String> stations) {
        this.hand = hand;
        this.schedule = schedule.write();
        this.stations = stations;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.hand);
        buffer.writeCompoundTag(this.schedule);
        buffer.writeVarInt(this.stations.size());
        this.stations.forEach(buffer::writeString);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hand = buffer.readEnumValue(EnumHand.class);
        try {
            this.schedule = buffer.readCompoundTag();
        } catch (IOException exception) {
            this.schedule = new NBTTagCompound();
        }
        int count = buffer.readVarInt();
        for (int i = 0; i < count; i++) {
            this.stations.add(buffer.readString(64));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ScheduleScreens.open(this.hand, Schedule.fromTag(this.schedule), this.stations);
    }
}

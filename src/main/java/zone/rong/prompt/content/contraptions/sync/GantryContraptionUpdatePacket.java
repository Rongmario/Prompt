/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * Where a gantry structure is along its shaft, and how fast it is going.
 *
 * <p>The client reads the shaft itself, so it already knows the speed. What it cannot work out is
 * how far the server has actually travelled, which is the coordinate here.
 */
public class GantryContraptionUpdatePacket extends PromptPacket {

    private int entityId;
    private double coord;
    private double motion;
    private double sequenceLimit;

    public GantryContraptionUpdatePacket() {}

    public GantryContraptionUpdatePacket(int entityId, double coord, double motion,
                                         double sequenceLimit) {
        this.entityId = entityId;
        this.coord = coord;
        this.motion = motion;
        this.sequenceLimit = sequenceLimit;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeDouble(this.coord);
        buffer.writeDouble(this.motion);
        buffer.writeDouble(this.sequenceLimit);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.coord = buffer.readDouble();
        this.motion = buffer.readDouble();
        this.sequenceLimit = buffer.readDouble();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.gantryUpdate(this.entityId, this.coord, this.motion,
            this.sequenceLimit);
    }
}

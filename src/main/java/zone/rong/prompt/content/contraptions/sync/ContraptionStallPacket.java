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
 * Where a structure stopped, and at what angle.
 *
 * <p>The client is interpolating the structure forward when it stalls, so it has to be told the
 * exact resting place rather than easing into it, or it keeps drifting into whatever stopped it.
 */
public class ContraptionStallPacket extends PromptPacket {

    private int entityId;
    private double x;
    private double y;
    private double z;
    private float angle;

    public ContraptionStallPacket() {}

    public ContraptionStallPacket(int entityId, double x, double y, double z, float angle) {
        this.entityId = entityId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.angle = angle;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeDouble(this.x);
        buffer.writeDouble(this.y);
        buffer.writeDouble(this.z);
        buffer.writeFloat(this.angle);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.x = buffer.readDouble();
        this.y = buffer.readDouble();
        this.z = buffer.readDouble();
        this.angle = buffer.readFloat();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.stalled(this.entityId, this.x, this.y, this.z, this.angle);
    }
}

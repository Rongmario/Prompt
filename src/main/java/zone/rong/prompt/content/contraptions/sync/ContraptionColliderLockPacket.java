/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.client.ContraptionRiderSync;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Another rider's height above a structure, so a lagging client does not drop them through it. */
public class ContraptionColliderLockPacket extends PromptPacket {

    private int contraptionId;
    private double offset;
    private int playerId;

    public ContraptionColliderLockPacket() {}

    public ContraptionColliderLockPacket(int contraptionId, double offset, int playerId) {
        this.contraptionId = contraptionId;
        this.offset = offset;
        this.playerId = playerId;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.contraptionId);
        buffer.writeDouble(this.offset);
        buffer.writeVarInt(this.playerId);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.contraptionId = buffer.readVarInt();
        this.offset = buffer.readDouble();
        this.playerId = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionRiderSync.lockReceived(this.contraptionId, this.playerId, this.offset);
    }
}

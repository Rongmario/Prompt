/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A rider telling the others how high above a structure they stand. */
public class ContraptionColliderLockRequestPacket extends PromptPacket {

    private int contraptionId;
    private double offset;

    public ContraptionColliderLockRequestPacket() {}

    public ContraptionColliderLockRequestPacket(int contraptionId, double offset) {
        this.contraptionId = contraptionId;
        this.offset = offset;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.contraptionId);
        buffer.writeDouble(this.offset);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.contraptionId = buffer.readVarInt();
        this.offset = buffer.readDouble();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null) {
            PromptNetwork.sendToClientsTracking(sender,
                new ContraptionColliderLockPacket(this.contraptionId, this.offset, sender.getEntityId()));
        }
    }
}

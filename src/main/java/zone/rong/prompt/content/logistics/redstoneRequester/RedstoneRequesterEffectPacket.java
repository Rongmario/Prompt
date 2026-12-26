/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.StockPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A requester was pulsed, and either sent its order or could not. */
public class RedstoneRequesterEffectPacket extends PromptPacket {

    private BlockPos pos;

    private boolean success;

    public RedstoneRequesterEffectPacket() {}

    public RedstoneRequesterEffectPacket(BlockPos pos, boolean success) {
        this.pos = pos;
        this.success = success;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.success);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.success = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        StockPacketHandlers.requesterEffect(this.pos, this.success);
    }
}

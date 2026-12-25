/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.client.EjectorTargetHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Tells the client that placed an ejector to send the spot it had picked. */
public class EjectorTargetRequestPacket extends PromptPacket {

    private BlockPos pos = BlockPos.ORIGIN;

    public EjectorTargetRequestPacket() {}

    public EjectorTargetRequestPacket(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        EjectorTargetHandler.flushSettings(this.pos);
    }
}

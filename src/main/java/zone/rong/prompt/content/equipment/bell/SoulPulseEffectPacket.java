/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.SoulPulseHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A haunted bell has sent out a pulse, which each client traces for itself. */
public class SoulPulseEffectPacket extends PromptPacket {

    private BlockPos pos;

    private int distance;

    public SoulPulseEffectPacket() {}

    public SoulPulseEffectPacket(BlockPos pos, int distance) {
        this.pos = pos;
        this.distance = distance;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeByte(this.distance);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.distance = buffer.readByte();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        SoulPulseHandler.add(new SoulPulseEffect(this.pos, this.distance));
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A link or ticker passed a request on, which clients show as a signal leaving it. */
public class WiFiEffectPacket extends PromptPacket {

    private BlockPos pos;

    public WiFiEffectPacket() {}

    public WiFiEffectPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void send(World world, BlockPos pos) {
        PromptNetwork.sendToClientsTracking(world, pos, new WiFiEffectPacket(pos));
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
        PackagerLinkEffects.play(this.pos);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.FlapPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Something went through a funnel, so its flaps swing. */
public class FunnelFlapPacket extends PromptPacket {

    private BlockPos pos;
    private boolean inward;

    public FunnelFlapPacket() {}

    public FunnelFlapPacket(BlockPos pos, boolean inward) {
        this.pos = pos;
        this.inward = inward;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.inward);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.inward = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        FlapPacketHandlers.funnel(this.pos, this.inward);
    }
}

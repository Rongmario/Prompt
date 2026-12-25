/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.FlapPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Something went through one side of a tunnel, so that side's flaps swing. */
public class TunnelFlapPacket extends PromptPacket {

    private BlockPos pos;
    private EnumFacing side;
    private boolean inward;

    public TunnelFlapPacket() {}

    public TunnelFlapPacket(BlockPos pos, EnumFacing side, boolean inward) {
        this.pos = pos;
        this.side = side;
        this.inward = inward;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeEnumValue(this.side);
        buffer.writeBoolean(this.inward);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.side = buffer.readEnumValue(EnumFacing.class);
        this.inward = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        FlapPacketHandlers.tunnel(this.pos, this.side, this.inward);
    }
}

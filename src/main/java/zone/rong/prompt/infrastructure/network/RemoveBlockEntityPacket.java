/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.network;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.BlockEntityPacketHandlers;

/**
 * The server dropped a block entity and kept its block. A client told only of the block's new state
 * holds on to the old block entity, because {@code SmartBlockEntity} outlives a state change.
 */
public class RemoveBlockEntityPacket extends PromptPacket {

    private BlockPos pos;

    public RemoveBlockEntityPacket() {}

    public RemoveBlockEntityPacket(BlockPos pos) {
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
        BlockEntityPacketHandlers.remove(this.pos);
    }
}

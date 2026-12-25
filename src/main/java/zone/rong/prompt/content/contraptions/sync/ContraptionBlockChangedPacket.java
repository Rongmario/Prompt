/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * One block inside a moving structure has changed state, which is how a door opened in the air
 * reaches the client that has to draw it.
 */
public class ContraptionBlockChangedPacket extends PromptPacket {

    private int entityId;
    private BlockPos localPos;
    private IBlockState newState;

    public ContraptionBlockChangedPacket() {}

    public ContraptionBlockChangedPacket(int entityId, BlockPos localPos, IBlockState newState) {
        this.entityId = entityId;
        this.localPos = localPos;
        this.newState = newState;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeBlockPos(this.localPos);
        buffer.writeVarInt(Block.getStateId(this.newState));
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.localPos = buffer.readBlockPos();
        this.newState = Block.getStateById(buffer.readVarInt());
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.blockChanged(this.entityId, this.localPos, this.newState);
    }
}

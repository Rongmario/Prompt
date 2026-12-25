/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.client.SuperGlueSelectionHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A block was set against glue, so slime bursts from the face that holds it. */
public class GlueEffectPacket extends PromptPacket {

    private BlockPos pos;
    private EnumFacing side;

    public GlueEffectPacket() {}

    public GlueEffectPacket(BlockPos pos, EnumFacing side) {
        this.pos = pos;
        this.side = side;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeByte(this.side.getIndex());
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.side = EnumFacing.byIndex(buffer.readByte());
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        SuperGlueSelectionHandler.spawnParticles(this.pos, this.side);
    }
}

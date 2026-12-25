/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The structure is going back into the world under this transform.
 *
 * <p>Sent so a client can put whoever was standing on it where the blocks ended up. Without it the
 * rider is left where the moving structure was, which on a bearing is somewhere else entirely.
 */
public class ContraptionDisassemblyPacket extends PromptPacket {

    private int entityId;
    private BlockPos offset;
    private int axis;
    private float angle;

    public ContraptionDisassemblyPacket() {}

    public ContraptionDisassemblyPacket(int entityId, StructureTransform transform) {
        this.entityId = entityId;
        this.offset = transform.offset;
        this.axis = transform.rotationAxis == null ? -1 : transform.rotationAxis.ordinal();
        this.angle = transform.angle;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeBlockPos(this.offset);
        buffer.writeByte(this.axis);
        buffer.writeFloat(this.angle);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.offset = buffer.readBlockPos();
        this.axis = buffer.readByte();
        this.angle = buffer.readFloat();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        EnumFacing.Axis rotationAxis =
            this.axis < 0 ? null : EnumFacing.Axis.values()[this.axis];
        StructureTransform transform = new StructureTransform(this.offset,
            rotationAxis == EnumFacing.Axis.X ? this.angle : 0,
            rotationAxis == EnumFacing.Axis.Y ? this.angle : 0,
            rotationAxis == EnumFacing.Axis.Z ? this.angle : 0);
        ContraptionPacketHandlers.disassembled(this.entityId, transform);
    }
}

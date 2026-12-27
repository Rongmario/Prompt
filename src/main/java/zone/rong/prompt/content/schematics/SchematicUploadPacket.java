/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** One piece of a schematic file on its way to a table. */
public class SchematicUploadPacket extends PromptPacket {

    /** Well inside the most a client's custom payload may carry. */
    public static final int PIECE = 30000;

    private BlockPos pos = BlockPos.ORIGIN;
    private String name = "";
    private int size;
    private int offset;
    private byte[] data = new byte[0];

    public SchematicUploadPacket() {}

    public SchematicUploadPacket(BlockPos pos, String name, int size, int offset, byte[] data) {
        this.pos = pos;
        this.name = name;
        this.size = size;
        this.offset = offset;
        this.data = data;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeString(this.name);
        buffer.writeVarInt(this.size);
        buffer.writeVarInt(this.offset);
        buffer.writeByteArray(this.data);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.name = buffer.readString(SchematicFiles.MAX_NAME);
        this.size = buffer.readVarInt();
        this.offset = buffer.readVarInt();
        this.data = buffer.readByteArray(PIECE);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null && sender.world.isBlockLoaded(this.pos)
            && sender.openContainer instanceof SchematicTableContainer menu
            && menu.table.getPos().equals(this.pos) && menu.canInteractWith(sender)) {
            menu.table.receive(sender, this.name, this.size, this.offset, this.data);
        }
    }
}

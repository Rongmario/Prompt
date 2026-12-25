/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A cart's coupling and stall state.
 *
 * <p>Sent whole rather than as a diff: it is a handful of bytes and only changes when a coupling is
 * made or broken, or when a structure starts or stops holding the cart.
 */
public class MinecartControllerUpdatePacket extends PromptPacket {

    private int entityId;
    private NBTTagCompound data = new NBTTagCompound();

    public MinecartControllerUpdatePacket() {}

    public MinecartControllerUpdatePacket(int entityId, NBTTagCompound data) {
        this.entityId = entityId;
        this.data = data;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeCompoundTag(this.data);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        try {
            NBTTagCompound read = buffer.readCompoundTag();
            this.data = read == null ? new NBTTagCompound() : read;
        } catch (java.io.IOException e) {
            this.data = new NBTTagCompound();
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.minecartController(this.entityId, this.data);
    }
}

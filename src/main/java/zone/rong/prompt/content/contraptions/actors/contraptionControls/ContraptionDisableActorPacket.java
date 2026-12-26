/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import java.io.IOException;

import io.netty.handler.codec.DecoderException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.client.ContraptionPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class ContraptionDisableActorPacket extends PromptPacket {

    private int entityId;
    private ItemStack filter;
    private boolean enable;

    public ContraptionDisableActorPacket() {}

    public ContraptionDisableActorPacket(int entityId, ItemStack filter, boolean enable) {
        this.entityId = entityId;
        this.filter = filter.copy();
        this.enable = enable;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeItemStack(this.filter);
        buffer.writeBoolean(this.enable);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        try {
            this.filter = buffer.readItemStack();
        } catch (IOException e) {
            throw new DecoderException(e);
        }
        this.enable = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionPacketHandlers.disableActors(this.entityId, this.filter, this.enable);
    }
}

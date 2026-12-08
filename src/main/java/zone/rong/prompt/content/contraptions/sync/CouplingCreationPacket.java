/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The two carts a player picked to couple. The server validates the pair itself, so the ids are all
 * that needs to travel.
 */
public class CouplingCreationPacket extends PromptPacket {

    private int firstCartId;
    private int secondCartId;

    public CouplingCreationPacket() {}

    public CouplingCreationPacket(int firstCartId, int secondCartId) {
        this.firstCartId = firstCartId;
        this.secondCartId = secondCartId;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.firstCartId);
        buffer.writeVarInt(this.secondCartId);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.firstCartId = buffer.readVarInt();
        this.secondCartId = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null) {
            CouplingHandler.tryToCoupleCarts(sender, sender.world, this.firstCartId,
                this.secondCartId);
        }
    }
}

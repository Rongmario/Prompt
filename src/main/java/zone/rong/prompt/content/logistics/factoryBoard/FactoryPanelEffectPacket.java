/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.client.FactoryPanelPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A request went over an arrow, or failed to. */
public class FactoryPanelEffectPacket extends PromptPacket {

    private FactoryPanelPosition from;

    private FactoryPanelPosition to;

    private boolean success;

    public FactoryPanelEffectPacket() {}

    public FactoryPanelEffectPacket(FactoryPanelPosition from, FactoryPanelPosition to,
                                    boolean success) {
        this.from = from;
        this.to = to;
        this.success = success;
    }

    @Override
    public void write(PacketBuffer buffer) {
        this.from.write(buffer);
        this.to.write(buffer);
        buffer.writeBoolean(this.success);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.from = FactoryPanelPosition.read(buffer);
        this.to = FactoryPanelPosition.read(buffer);
        this.success = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        FactoryPanelPacketHandlers.effect(this.from, this.to, this.success);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.client.CarriageSounds;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Tells clients that a train's horn started or stopped. */
public class TrainHonkEffectPacket extends PromptPacket {

    private UUID train;
    private boolean honk;

    public TrainHonkEffectPacket() {}

    public TrainHonkEffectPacket(UUID train, boolean honk) {
        this.train = train;
        this.honk = honk;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeUniqueId(this.train);
        buffer.writeBoolean(this.honk);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.train = buffer.readUniqueId();
        this.honk = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        CarriageSounds.honk(this.train, this.honk);
    }
}

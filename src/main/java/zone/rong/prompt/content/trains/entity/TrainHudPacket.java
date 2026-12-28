/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.client.TrainHud;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Tells a driver how fast their train is going and how far the throttle is open. */
public class TrainHudPacket extends PromptPacket {

    private float speed;
    private double throttle;

    public TrainHudPacket() {}

    /** {@code speed} is a share of the fastest the train may be driven. */
    public TrainHudPacket(float speed, double throttle) {
        this.speed = speed;
        this.throttle = throttle;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeFloat(this.speed);
        buffer.writeDouble(this.throttle);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.speed = buffer.readFloat();
        this.throttle = buffer.readDouble();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        TrainHud.update(this.speed, this.throttle);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The driver turned the wheel a notch, which raises or lowers how fast the train may be driven. */
public class ControlsThrottlePacket extends PromptPacket {

    private static final double STEP = 1 / 18.0D;

    private boolean up;

    public ControlsThrottlePacket() {}

    public ControlsThrottlePacket(boolean up) {
        this.up = up;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.up);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.up = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null
            || !(sender.getRidingEntity() instanceof CarriageContraptionEntity entity)
            || entity.getDriver() != sender || entity.getCarriage() == null) {
            return;
        }
        Train train = entity.getCarriage().train;
        train.throttle = MathHelper.clamp(train.throttle + (this.up ? STEP : -STEP), STEP, 1);
        sender.sendStatusMessage(new TextComponentTranslation("prompt.train.throttle",
            (int) Math.round(train.throttle * 100) + "%"), true);
    }
}

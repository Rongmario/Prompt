/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The driver pressed or let go of the horn. */
public class TrainHonkPacket extends PromptPacket {

    private boolean honk;

    public TrainHonkPacket() {}

    public TrainHonkPacket(boolean honk) {
        this.honk = honk;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.honk);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.honk = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !(sender.getRidingEntity() instanceof CarriageContraptionEntity entity)
            || entity.getDriver() != sender || entity.trainId == null) {
            return;
        }
        AllAdvancements.TRAIN_WHISTLE.awardTo(sender);
        PromptNetwork.sendToAll(new TrainHonkEffectPacket(entity.trainId, this.honk));
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A player's own client found them in the path of a train. */
public class TrainCollisionPacket extends PromptPacket {

    private int damage;
    private int carriage;

    public TrainCollisionPacket() {}

    public TrainCollisionPacket(int damage, int carriage) {
        this.damage = damage;
        this.carriage = carriage;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.damage);
        buffer.writeVarInt(this.carriage);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.damage = buffer.readVarInt();
        this.carriage = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || this.damage <= 0) {
            return;
        }
        Entity entity = sender.world.getEntityByID(this.carriage);
        if (!(entity instanceof CarriageContraptionEntity train)
            || !train.getEntityBoundingBox().grow(8).intersects(sender.getEntityBoundingBox())) {
            return;
        }
        sender.attackEntityFrom(PromptDamageSources.runOver(train), this.damage);
    }
}

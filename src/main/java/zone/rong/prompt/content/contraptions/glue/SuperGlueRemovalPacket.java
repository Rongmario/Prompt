/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A left click on a glued box with glue in hand. */
public class SuperGlueRemovalPacket extends PromptPacket {

    private int entityId;
    private BlockPos soundSource;

    public SuperGlueRemovalPacket() {}

    public SuperGlueRemovalPacket(int entityId, BlockPos soundSource) {
        this.entityId = entityId;
        this.soundSource = soundSource;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeBlockPos(this.soundSource);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.soundSource = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null) {
            apply(sender, this.entityId, this.soundSource);
        }
    }

    public static void apply(EntityPlayer player, int entityId, BlockPos soundSource) {
        Entity entity = player.world.getEntityByID(entityId);
        if (!(entity instanceof SuperGlueEntity glue) || !player.capabilities.allowEdit
            || player.getDistanceSq(glue) > 32 * 32) {
            return;
        }
        AllSoundEvents.SLIME_ADDED.playOnServer(player.world, soundSource, 0.5F, 0.5F);
        glue.spawnParticles();
        glue.setDead();
    }
}

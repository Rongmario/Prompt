/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A rider picked a floor on the console inside the cabin. */
public class ElevatorTargetFloorPacket extends PromptPacket {

    private int entityId;
    private int targetY;

    public ElevatorTargetFloorPacket() {}

    public ElevatorTargetFloorPacket(int entityId, int targetY) {
        this.entityId = entityId;
        this.targetY = targetY;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeVarInt(this.targetY);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.targetY = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        Entity entity = sender.world.getEntityByID(this.entityId);
        if (entity instanceof AbstractContraptionEntity contraption && entity.getDistanceSq(sender) <= 50 * 50
            && contraption.getContraption() instanceof ElevatorContraption elevator) {
            elevator.call(sender.world, this.targetY);
        }
    }
}

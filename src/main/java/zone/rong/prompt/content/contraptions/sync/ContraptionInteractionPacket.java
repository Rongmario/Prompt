/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A player clicked a block inside a moving structure.
 *
 * <p>The client finds the block itself, because only it knows where the structure is being drawn
 * mid-tick, and then tells the server which one it was. The server repeats the reach check against
 * the entity rather than the block, since the block is not in the world to check against.
 */
public class ContraptionInteractionPacket extends PromptPacket {

    private int entityId;
    private BlockPos localPos;
    private EnumFacing face;
    private EnumHand hand;

    public ContraptionInteractionPacket() {}

    public ContraptionInteractionPacket(AbstractContraptionEntity target, EnumHand hand,
                                        BlockPos localPos, EnumFacing face) {
        this.entityId = target.getEntityId();
        this.hand = hand;
        this.localPos = localPos;
        this.face = face;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeBlockPos(this.localPos);
        buffer.writeByte(this.face.getIndex());
        buffer.writeBoolean(this.hand == EnumHand.MAIN_HAND);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.localPos = buffer.readBlockPos();
        this.face = EnumFacing.byIndex(buffer.readByte());
        this.hand = buffer.readBoolean() ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        Entity entity = sender.world.getEntityByID(this.entityId);
        if (!(entity instanceof AbstractContraptionEntity contraptionEntity)) {
            return;
        }

        AxisAlignedBB bounds = contraptionEntity.getEntityBoundingBox();
        double reach = sender.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 10
            + Math.max(bounds.maxX - bounds.minX, bounds.maxY - bounds.minY);
        if (!sender.canEntityBeSeen(entity)) {
            reach -= 3;
        }
        if (sender.getDistanceSq(entity) > reach * reach) {
            return;
        }

        if (contraptionEntity.handlePlayerInteraction(sender, this.hand, this.localPos)) {
            sender.swingArm(this.hand);
        }
    }
}

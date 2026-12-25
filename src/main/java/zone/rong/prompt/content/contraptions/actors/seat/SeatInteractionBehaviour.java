/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.seat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;

/** A mob that bumps into an empty seat of a moving structure takes it. */
public class SeatInteractionBehaviour extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        return false;
    }

    @Override
    public void handleEntityCollision(Entity entity, BlockPos localPos,
                                      AbstractContraptionEntity contraptionEntity) {
        if (entity.world.isRemote || entity.isRiding() || !SeatBlock.canSit(entity)) {
            return;
        }
        int seat = contraptionEntity.getContraption().getSeats().indexOf(localPos);
        if (seat != -1) {
            contraptionEntity.addSittingPassenger(entity, seat);
        }
    }
}

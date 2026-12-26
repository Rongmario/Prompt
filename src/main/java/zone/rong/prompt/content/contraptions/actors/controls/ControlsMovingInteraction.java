/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.controls;

import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;

/**
 * Clicking the controls on a moving structure binds the player to them: they ride the structure
 * from that block and stay there until they sneak off.
 *
 * <p>Create also drives a train from here. The rider's keys do not reach Prompt's trains yet, so
 * the binding seats the player and no more.
 */
public class ControlsMovingInteraction extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        if (player.isSneaking() || player.isRiding()) {
            return false;
        }
        if (contraptionEntity.world.isRemote) {
            return true;
        }

        BlockPos taken = contraptionEntity.getControlsSeat();
        if (taken != null && !taken.equals(localPos)) {
            return false;
        }

        if (contraptionEntity instanceof CarriageContraptionEntity carriage
            && !carriage.startDriving()) {
            return false;
        }
        contraptionEntity.setControlsSeat(localPos);
        if (!player.startRiding(contraptionEntity, true)) {
            contraptionEntity.setControlsSeat(null);
            return false;
        }
        return true;
    }
}

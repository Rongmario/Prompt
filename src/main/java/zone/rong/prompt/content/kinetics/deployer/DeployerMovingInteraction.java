/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;

/**
 * Clicking a deployer on a moving structure swaps what it holds, or switches its mode with a
 * wrench.
 */
public class DeployerMovingInteraction extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        if (contraption == null) {
            return false;
        }
        for (Contraption.Actor actor : contraption.getActors()) {
            MovementContext context = actor.context;
            if (context == null || !actor.info.pos().equals(localPos)) {
                continue;
            }
            if (contraptionEntity.world.isRemote) {
                return true;
            }
            DeployerFakePlayer deployer = DeployerMovementBehaviour.getPlayer(context);
            if (deployer == null) {
                return false;
            }
            ItemStack held = player.getHeldItem(hand);
            if (held.getItem() == AllItems.WRENCH.get()) {
                if (context.blockEntityData != null) {
                    Mode mode = Mode.values()[context.blockEntityData.getInteger("Mode")];
                    context.blockEntityData.setInteger("Mode",
                        (mode == Mode.USE ? Mode.PUNCH : Mode.USE).ordinal());
                    deployer.clearBreakingProgress();
                }
                return true;
            }
            ItemStack taken = held.copy();
            player.setHeldItem(hand, deployer.getHeldItemMainhand().copy());
            deployer.setHeldItem(EnumHand.MAIN_HAND, taken);
            return true;
        }
        return false;
    }
}

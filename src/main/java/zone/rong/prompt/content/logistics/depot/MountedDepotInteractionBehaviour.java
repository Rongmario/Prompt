/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.api.contraption.storage.MountedItemStorage;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

/** A click on a riding depot swaps what is on it with what is held. */
public class MountedDepotInteractionBehaviour extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        if (hand == EnumHand.OFF_HAND) {
            return false;
        }
        if (player.world.isRemote) {
            return true;
        }
        MountedItemStorage depot = contraptionEntity.getContraption().getStorage().getItemsAt(localPos);
        if (depot == null) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        ItemStack lying = depot.getStackInSlot(0).copy();
        if (lying.isEmpty() && held.isEmpty()) {
            return true;
        }
        depot.setStackInSlot(0, held.copy());
        player.setHeldItem(hand, lying);
        AllSoundEvents.DEPOT_PLOP.playOnServer(player.world,
            new BlockPos(contraptionEntity.toGlobalVector(VecHelper.getCenterOf(localPos), 1.0F)));
        return true;
    }
}

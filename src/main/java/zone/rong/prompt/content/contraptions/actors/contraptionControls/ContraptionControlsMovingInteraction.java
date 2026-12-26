/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.contraptions.elevator.ElevatorTargetFloorPacket;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

public class ContraptionControlsMovingInteraction extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        MovementContext context = contextAt(contraption, localPos);
        if (context == null) {
            return false;
        }
        if (contraption instanceof ElevatorContraption elevator) {
            return this.pickFloor(contraptionEntity, elevator, context);
        }
        if (contraptionEntity.world.isRemote) {
            ContraptionControlsMovement.getAnimation(context).press();
            return true;
        }

        ItemStack filter = ContraptionControlsMovement.getFilter(context);
        boolean disable = true;
        boolean othersStayOff = false;
        List<ItemStack> disabled = contraption.getDisabledActors();
        for (ItemStack present : new ArrayList<>(disabled)) {
            boolean same = ContraptionControlsMovement.isSameFilter(present, filter);
            if (present.isEmpty() || same) {
                disabled.remove(present);
                disable = false;
                othersStayOff |= !same;
            }
        }

        // Switching one kind back on while all are off leaves every other kind off by name.
        if (othersStayOff) {
            contraption.forEachActor((behaviour, actor) -> {
                ItemStack kind = behaviour.canBeDisabledVia(actor);
                if (kind == null || ContraptionControlsMovement.isSameFilter(kind, filter)
                    || contraption.isActorTypeDisabled(kind)) {
                    return;
                }
                disabled.add(kind);
                send(contraptionEntity, kind, false);
            });
        }

        if (filter.isEmpty()) {
            disabled.clear();
        }
        if (disable) {
            disabled.add(filter);
        }
        contraption.setActorsActive(filter, !disable);
        ContraptionControlsBlockEntity.sendStatus(player, filter, !disable);
        send(contraptionEntity, filter, !disable);
        AllSoundEvents.CONTROLLER_CLICK.play(contraptionEntity.world, null,
            new BlockPos(contraptionEntity.toGlobalVector(VecHelper.getCenterOf(localPos), 1)),
            1, disable ? 0.8F : 1.5F);
        return true;
    }

    private boolean pickFloor(AbstractContraptionEntity entity, ElevatorContraption elevator,
                              MovementContext context) {
        if (!entity.world.isRemote) {
            BlockPos pos = new BlockPos(
                entity.toGlobalVector(VecHelper.getCenterOf(context.localPos), 1));
            AllSoundEvents.CONTROLLER_CLICK.play(entity.world, null, pos, 1, 1.5F);
            AllSoundEvents.CONTRAPTION_ASSEMBLE.play(entity.world, null, pos, 0.75F, 0.8F);
            return true;
        }
        if (!(ContraptionControlsMovement.getAnimation(context)
            instanceof ElevatorFloorSelection selection)) {
            return false;
        }
        selection.update(elevator);
        if (!elevator.getFloors().isEmpty() && selection.targetY != elevator.getClientYTarget()) {
            PromptNetwork.sendToServer(
                new ElevatorTargetFloorPacket(entity.getEntityId(), selection.targetY));
            selection.press();
        }
        return true;
    }

    private static @Nullable MovementContext contextAt(Contraption contraption, BlockPos localPos) {
        for (Contraption.Actor actor : contraption.getActors()) {
            if (actor.info.pos().equals(localPos)) {
                return actor.context;
            }
        }
        return null;
    }

    private static void send(AbstractContraptionEntity entity, ItemStack filter, boolean enable) {
        PromptNetwork.sendToClientsTracking(entity,
            new ContraptionDisableActorPacket(entity.getEntityId(), filter, enable));
    }
}

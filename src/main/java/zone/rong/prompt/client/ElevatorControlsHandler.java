/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsSlot;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ElevatorFloorSelection;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.foundation.utility.RaycastHelper;

/** The wheel scrolls through the floors while the crosshair is on a console in a cabin. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ElevatorControlsHandler {

    private ElevatorControlsHandler() {}

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.getDwheel() == 0 || player == null || player.isSpectator()
            || client.currentScreen != null) {
            return;
        }

        Vec3d origin = player.getPositionEyes(1.0F);
        Vec3d target = RaycastHelper.getTraceTarget(player,
            client.playerController.getBlockReachDistance(), origin);
        AxisAlignedBB searched = new AxisAlignedBB(origin.x, origin.y, origin.z, target.x, target.y,
            target.z).grow(16);

        for (AbstractContraptionEntity entity : client.world.getEntities(AbstractContraptionEntity.class,
            candidate -> candidate.getContraption() instanceof ElevatorContraption
                && candidate.getEntityBoundingBox().intersects(searched))) {
            RayTraceResult hit = ContraptionHandlerClient.rayTraceContraption(origin, target, entity);
            if (hit != null && scroll(entity, hit, event.getDwheel() > 0 ? 1 : -1)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    private static boolean scroll(AbstractContraptionEntity entity, RayTraceResult hit, int step) {
        ElevatorContraption elevator = (ElevatorContraption) entity.getContraption();
        BlockPos pos = hit.getBlockPos();
        StructureBlockInfo info = elevator.getBlocks().get(pos);
        if (info == null || info.state().getBlock() != AllBlocks.CONTRAPTION_CONTROLS.get()) {
            return false;
        }
        ContraptionControlsSlot slot = new ContraptionControlsSlot();
        Vec3d local = hit.hitVec.subtract(pos.getX(), pos.getY(), pos.getZ());
        if (local.distanceTo(slot.getLocalOffset(info.state(), EnumFacing.UP)) > slot.getScale() * 0.85) {
            return false;
        }

        for (Contraption.Actor actor : elevator.getActors()) {
            if (actor.context == null || !actor.info.pos().equals(pos)
                || !(ContraptionControlsMovement.getAnimation(actor.context)
                    instanceof ElevatorFloorSelection selection)) {
                continue;
            }
            int before = selection.currentIndex;
            selection.currentIndex += step;
            selection.update(elevator);
            if (before != selection.currentIndex && !elevator.getFloors().isEmpty()) {
                float pitch = 1 + 0.5F * selection.currentIndex / elevator.getFloors().size();
                AllSoundEvents.SCROLL_VALUE.play(entity.world, Minecraft.getMinecraft().player,
                    new BlockPos(entity.toGlobalVector(hit.hitVec, 1.0F)), 1, pitch);
            }
            return true;
        }
        return false;
    }
}

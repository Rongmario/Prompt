/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripInteractionPacket;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Lets a grip hit and use entities. The client looks no further than 3 blocks for one, and the
 * server takes its word no further than 6.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public final class ExtendoGripReach {

    private static final double SERVER_LIMIT = 36;

    private ExtendoGripReach() {}

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        if (event.getButton() >= 0 && event.isButtonstate()) {
            aim();
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (client.gameSettings.keyBindAttack.isKeyDown()
            || client.gameSettings.keyBindUseItem.isKeyDown()) {
            aim();
        }
    }

    /** Points the crosshair at a far entity just before the game acts on the click. */
    private static void aim() {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        RayTraceResult seen = client.objectMouseOver;
        if (player == null || client.currentScreen != null || !ExtendoGripItem.isHolding(player)
            || seen != null && seen.typeOfHit != RayTraceResult.Type.MISS) {
            return;
        }
        double reach = client.playerController.getBlockReachDistance()
            - (player.isCreative() ? 0 : 0.5);
        Vec3d from = player.getPositionEyes(1.0F);
        Vec3d to = from.add(player.getLook(1.0F).scale(reach));
        AxisAlignedBB sweep = player.getEntityBoundingBox()
            .expand(to.x - from.x, to.y - from.y, to.z - from.z).grow(1);
        Entity found = null;
        Vec3d hit = null;
        double nearest = reach * reach;
        for (Entity entity : client.world.getEntitiesInAABBexcluding(player, sweep,
            entity -> entity.canBeCollidedWith())) {
            RayTraceResult result = entity.getEntityBoundingBox()
                .grow(entity.getCollisionBorderSize()).calculateIntercept(from, to);
            if (result != null && from.squareDistanceTo(result.hitVec) < nearest) {
                nearest = from.squareDistanceTo(result.hitVec);
                found = entity;
                hit = result.hitVec;
            }
        }
        if (found != null) {
            client.objectMouseOver = new RayTraceResult(found, hit);
            client.pointedEntity = found;
        }
    }

    @SubscribeEvent
    public static void attackFar(AttackEntityEvent event) {
        if (isFar(event.getEntityPlayer(), event.getTarget())) {
            PromptNetwork.sendToServer(
                new ExtendoGripInteractionPacket(event.getTarget().getEntityId()));
        }
    }

    @SubscribeEvent
    public static void useFar(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isFar(event.getEntityPlayer(), event.getTarget())) {
            PromptNetwork.sendToServer(new ExtendoGripInteractionPacket(
                event.getTarget().getEntityId(), event.getHand(), event.getLocalPos()));
        }
    }

    private static boolean isFar(EntityPlayer player, Entity target) {
        return player.world.isRemote && player.getDistanceSq(target) >= SERVER_LIMIT
            && ExtendoGripItem.isHolding(player);
    }
}

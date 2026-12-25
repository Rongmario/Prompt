/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.infrastructure.config.ClientConfig;
import zone.rong.prompt.foundation.utility.AngleHelper;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.sync.ContraptionInteractionPacket;
import zone.rong.prompt.foundation.utility.RaycastHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Clicking a block that is not in the world.
 *
 * <p>The client decides what was clicked, because only it knows where the structure is being drawn
 * part way through a tick, and then tells the server which block it was. The ray trace runs in the
 * structure's own frame, where its blocks sit on the grid.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ContraptionHandlerClient {

    private ContraptionHandlerClient() {}

    /**
     * Takes a press of the use key before vanilla acts on it, whatever is held and whatever stands
     * behind the structure. A block, an item or a cart behind it never sees the click.
     *
     * <p>Vanilla's own interact events come once per hand, only for some held items, and a click
     * cancelled there still reaches the server.
     */
    private static AbstractContraptionEntity seatedOn;
    private static float seatedYaw;

    @SubscribeEvent
    public static void turnSeatedPlayer(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (!ClientConfig.ROTATE_WHEN_SEATED || player == null
            || !(player.getRidingEntity() instanceof AbstractContraptionEntity entity)) {
            seatedOn = null;
            return;
        }
        float yaw = entity.getRotationState().yRotation;
        if (entity == seatedOn) {
            player.rotationYaw += AngleHelper.shortestAngleDiff(yaw, seatedYaw);
        }
        seatedOn = entity;
        seatedYaw = yaw;
    }

    @SubscribeEvent
    public static void onInput(InputEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        KeyBinding use = client.gameSettings.keyBindUseItem;
        EntityPlayerSP player = client.player;
        if (player == null || client.currentScreen != null || !use.isKeyDown()
            || player.isSpectator() || player.isHandActive() || player.isRowingBoat()
            || client.playerController.getIsHittingBlock()) {
            return;
        }
        // Asked only once the press is known to be meant for a structure, because asking uses it up.
        Click click = findClick(client, player);
        if (click == null || !use.isPressed()) {
            return;
        }
        KeyBinding.setKeyBindState(use.getKeyCode(), false);

        BlockPos localPos = click.hit().getBlockPos();
        if (click.entity().handlePlayerInteraction(player, EnumHand.MAIN_HAND, localPos)) {
            PromptNetwork.sendToServer(new ContraptionInteractionPacket(click.entity(),
                EnumHand.MAIN_HAND, localPos, click.hit().sideHit));
            player.swingArm(EnumHand.MAIN_HAND);
        }
    }

    /** The nearest structure block under the crosshair, unless something in the world is nearer. */
    private static @Nullable Click findClick(Minecraft client, EntityPlayerSP player) {
        Vec3d origin = player.getPositionEyes(1.0F);
        double reach = client.playerController.getBlockReachDistance();
        Vec3d target = RaycastHelper.getTraceTarget(player, reach, origin);
        AxisAlignedBB searched = new AxisAlignedBB(origin.x, origin.y, origin.z, target.x, target.y,
            target.z).grow(16);

        RayTraceResult inWorld = client.objectMouseOver;
        double bestDistance = inWorld == null || inWorld.hitVec == null ? reach
            : inWorld.hitVec.distanceTo(origin);
        Click best = null;

        for (AbstractContraptionEntity contraptionEntity : client.world.getEntities(
            AbstractContraptionEntity.class,
            entity -> entity.getEntityBoundingBox().intersects(searched))) {
            RayTraceResult result = rayTraceContraption(origin, target, contraptionEntity);
            if (result == null) {
                continue;
            }

            double distance =
                contraptionEntity.toGlobalVector(result.hitVec, 1.0F).distanceTo(origin);
            if (distance > bestDistance) {
                continue;
            }
            bestDistance = distance;
            best = new Click(contraptionEntity, result);
        }
        return best;
    }

    /**
     * The first of the structure's blocks the ray meets, in the structure's own coordinates.
     *
     * <p>Every neighbour but the one above is checked at each step, because a block's shape may
     * reach outside its own cube and the ray would otherwise pass through the part that sticks out.
     */
    public static @Nullable RayTraceResult rayTraceContraption(Vec3d origin, Vec3d target,
                                                               AbstractContraptionEntity entity) {
        Contraption contraption = entity.getContraption();
        if (contraption == null) {
            return null;
        }

        Vec3d localOrigin = entity.toLocalVector(origin, 1.0F);
        Vec3d localTarget = entity.toLocalVector(target, 1.0F);
        ContraptionWorld structure = contraption.getContraptionWorld(entity.world);
        RayTraceResult[] found = new RayTraceResult[1];

        RaycastHelper.PredicateTraceResult result =
            RaycastHelper.rayTraceUntil(localOrigin, localTarget, stepped -> {
                for (EnumFacing side : EnumFacing.values()) {
                    if (side == EnumFacing.UP) {
                        continue;
                    }
                    BlockPos pos = side == EnumFacing.DOWN ? stepped : stepped.offset(side);
                    StructureBlockInfo info = contraption.getBlocks().get(pos);
                    if (info == null) {
                        continue;
                    }
                    IBlockState state = info.state();
                    RayTraceResult hit = state.collisionRayTrace(structure, pos, localOrigin,
                        localTarget);
                    if (hit != null) {
                        found[0] = hit;
                        return true;
                    }
                }
                return false;
            });

        return result == null || result.missed() ? null : found[0];
    }

    private record Click(AbstractContraptionEntity entity, RayTraceResult hit) {}
}

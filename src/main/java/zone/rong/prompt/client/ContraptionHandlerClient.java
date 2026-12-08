/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.lang.ref.WeakReference;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionHandler;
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

    /** Right clicking air, which is what a contraption in front of the player looks like. */
    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        tryInteract(event.getEntityPlayer(), event.getHand(), Double.MAX_VALUE);
    }

    /**
     * Right clicking a block behind the structure. The nearer of the two wins, so a platform does
     * not stop a player using the wall it is passing.
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.world.isRemote) {
            return;
        }
        Vec3d hit = event.getHitVec();
        double blockDistance = hit == null ? Double.MAX_VALUE
            : hit.distanceTo(player.getPositionEyes(1.0F));
        if (tryInteract(player, event.getHand(), blockDistance)) {
            event.setCanceled(true);
        }
    }

    private static boolean tryInteract(EntityPlayer player, EnumHand hand, double maxDistance) {
        Minecraft client = Minecraft.getMinecraft();
        if (!(player instanceof EntityPlayerSP) || player.isSpectator() || client.world == null) {
            return false;
        }

        Vec3d origin = player.getPositionEyes(1.0F);
        double reach = client.playerController.getBlockReachDistance();
        Vec3d target = RaycastHelper.getTraceTarget(player, reach, origin);
        AxisAlignedBB searched = new AxisAlignedBB(origin.x, origin.y, origin.z, target.x, target.y,
            target.z).grow(16);

        double bestDistance = maxDistance;
        RayTraceResult bestResult = null;
        AbstractContraptionEntity bestEntity = null;

        for (WeakReference<AbstractContraptionEntity> reference
            : ContraptionHandler.loadedIn(client.world)) {
            AbstractContraptionEntity contraptionEntity = reference.get();
            if (contraptionEntity == null
                || !contraptionEntity.getEntityBoundingBox().intersects(searched)) {
                continue;
            }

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
            bestResult = result;
            bestEntity = contraptionEntity;
        }

        if (bestResult == null) {
            return false;
        }

        BlockPos localPos = bestResult.getBlockPos();
        EnumFacing face = bestResult.sideHit;
        if (!bestEntity.handlePlayerInteraction(player, hand, localPos)) {
            return false;
        }

        PromptNetwork.sendToServer(
            new ContraptionInteractionPacket(bestEntity, hand, localPos, face));
        player.swingArm(hand);
        return true;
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
}

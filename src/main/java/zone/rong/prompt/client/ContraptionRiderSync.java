/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.sync.ContraptionColliderLockRequestPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Holds riders to a structure that only travels, where a tick of lag would otherwise leave them
 * inside its floor or under it, and keeps other riders from walking on the spot.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ContraptionRiderSync {

    private static final String SWING = "PromptLimbSwing";
    private static final String SWING_AGE = "PromptLimbSwingAge";

    /** The structure under the local player, and how far above its origin they stood. */
    private static WeakReference<AbstractContraptionEntity> lockedOn = new WeakReference<>(null);
    private static double lockOffset;
    private static int cooldown;

    private static final Map<AbstractContraptionEntity, Map<EntityPlayer, Double>> REMOTE_LOCKS =
        new WeakHashMap<>();

    private ContraptionRiderSync() {}

    public static void standingOn(AbstractContraptionEntity contraption, Entity player) {
        lockedOn = new WeakReference<>(contraption);
        lockOffset = player.posY - contraption.posY;
    }

    public static void holdLocalPlayer(AbstractContraptionEntity contraption, Vec3d motion) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (lockedOn.get() != contraption || player == null || player.isRiding()) {
            return;
        }
        NetHandlerPlayClient connection = Minecraft.getMinecraft().getConnection();
        if (connection != null && connection.getPlayerInfoMap().size() > 1 && --cooldown <= 0) {
            PromptNetwork.sendToServer(new ContraptionColliderLockRequestPacket(contraption.getEntityId(),
                player.posY - contraption.posY));
            cooldown = 3;
        }

        // Only a rider drifting against the way they should be is put back.
        double trend = Math.signum(player.posY - contraption.posY - lockOffset);
        if (trend == 0 || trend == Math.signum(motion.y - player.motionY)) {
            return;
        }
        double speed = motion.y * motion.y;
        if (trend > 0 && speed < 0.1 || speed < 0.05) {
            return;
        }
        if (!hold(player, contraption, lockOffset)) {
            lockedOn = new WeakReference<>(null);
        }
    }

    public static void holdRemotePlayer(AbstractContraptionEntity contraption, Entity entity) {
        if (!(entity instanceof EntityPlayer player) || player.isRiding()) {
            return;
        }
        Map<EntityPlayer, Double> locks = REMOTE_LOCKS.getOrDefault(contraption, Collections.emptyMap());
        double offset = locks.getOrDefault(player, player.posY - contraption.posY);
        if (!hold(player, contraption, offset)) {
            locks.remove(player);
        }
    }

    /** Puts the player on whatever of the structure is under where they should be standing. */
    private static boolean hold(EntityPlayer player, AbstractContraptionEntity contraption, double offset) {
        AxisAlignedBB box = player.getEntityBoundingBox().grow(-0.25D, 0, -0.25D);
        double top = player.stepHeight + contraption.posY + offset;
        double length = Math.max(5, Math.abs(player.posY - top));
        double nearest = Double.MAX_VALUE;

        for (int corner = 0; corner < 4; corner++) {
            Vec3d start = new Vec3d(corner / 2 == 0 ? box.minX : box.maxX, top,
                corner % 2 == 0 ? box.minZ : box.maxZ);
            RayTraceResult hit = ContraptionHandlerClient.rayTraceContraption(start,
                start.add(0, -length, 0), contraption);
            if (hit != null) {
                nearest = Math.min(nearest, top - contraption.toGlobalVector(hit.hitVec, 1.0F).y);
            }
        }

        if (nearest > length) {
            return false;
        }
        player.setPosition(player.posX, top - nearest, player.posZ);
        return true;
    }

    public static void lockReceived(int contraptionId, int playerId, double offset) {
        if (Minecraft.getMinecraft().world.getEntityByID(contraptionId)
                instanceof AbstractContraptionEntity contraption
            && Minecraft.getMinecraft().world.getEntityByID(playerId) instanceof EntityOtherPlayerMP player) {
            REMOTE_LOCKS.computeIfAbsent(contraption, key -> new WeakHashMap<>()).put(player, offset);
        }
    }

    public static void limbSwing(int entityId, Vec3d position, float swing) {
        if (Minecraft.getMinecraft().world.getEntityByID(entityId) instanceof EntityOtherPlayerMP player) {
            player.getEntityData().setFloat(SWING, swing);
            player.getEntityData().setInteger(SWING_AGE, 0);
            player.setPositionAndRotationDirect(position.x, position.y, position.z, player.rotationYaw,
                player.rotationPitch, 2, false);
        }
    }

    /** Runs before the player's walk is animated from how far they went this tick. */
    @SubscribeEvent
    public static void overrideWalk(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityOtherPlayerMP player)) {
            return;
        }
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(SWING_AGE)) {
            return;
        }
        int age = data.getInteger(SWING_AGE);
        data.setInteger(SWING_AGE, age + 1);
        if (age > 5) {
            data.removeTag(SWING_AGE);
            data.removeTag(SWING);
            return;
        }
        player.prevPosX = player.posX - data.getFloat(SWING) / 4;
        player.prevPosZ = player.posZ;
    }
}

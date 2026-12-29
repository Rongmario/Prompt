/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.entity.TrainRelocationPacket;
import zone.rong.prompt.content.trains.track.CurvedTrackSelectionPacket;
import zone.rong.prompt.content.trains.track.TrackTargetingBlockItem;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.CurvedTrackDestroyPacket;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Finds the piece of curve under the crosshair, which no block stands on. Attacking it, or using a
 * wrench on it while sneaking, breaks the whole curve. Using a station or signal on it picks the
 * spot.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class CurvedTrackInteraction {

    private static @Nullable Selection selected;

    private CurvedTrackInteraction() {}

    record Selection(BlockPos pos, BlockPos target, int segment) {}

    static @Nullable Selection selected() {
        return selected;
    }

    /** Whether the player looks along the curve from its start towards its end. */
    static boolean looksAlong(EntityPlayer player, BezierConnection curve, int segment) {
        double t = curve.getSegmentT(segment);
        return curve.getPosition(Math.min(1, t + 0.01D))
            .subtract(curve.getPosition(Math.max(0, t - 0.01D)))
            .dotProduct(player.getLookVec()) > 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || client.isGamePaused()) {
            return;
        }
        selected = null;
        EntityPlayerSP player = client.player;
        if (player == null || player.isSpectator()) {
            return;
        }

        Vec3d eye = player.getPositionEyes(1);
        double reach = client.playerController.getBlockReachDistance();
        Vec3d end = eye.add(player.getLook(1).scale(reach));
        RayTraceResult hit = client.objectMouseOver;
        double nearest = hit == null || hit.typeOfHit == RayTraceResult.Type.MISS
            ? reach * reach : hit.hitVec.squareDistanceTo(eye);
        BezierConnection found = null;

        for (TileEntity tile : client.world.loadedTileEntityList) {
            if (!(tile instanceof TrackBlockEntity track)) {
                continue;
            }
            for (BezierConnection curve : track.getConnections().values()) {
                if (!curve.primary) {
                    continue;
                }
                for (int i = 0; i <= curve.getSegmentCount(); i++) {
                    Vec3d at = curve.getPosition(curve.getSegmentT(i));
                    AxisAlignedBB box = new AxisAlignedBB(at.x - 0.75D, at.y, at.z - 0.75D,
                        at.x + 0.75D, at.y + 0.25D, at.z + 0.75D);
                    RayTraceResult intercept = box.calculateIntercept(eye, end);
                    if (intercept != null && intercept.hitVec.squareDistanceTo(eye) < nearest) {
                        nearest = intercept.hitVec.squareDistanceTo(eye);
                        selected = new Selection(track.getPos(), curve.getKey(), i);
                        found = curve;
                    }
                }
            }
        }
        if (found != null) {
            outline(found, selected.segment);
        }
    }

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (selected == null || !event.isButtonstate() || client.currentScreen != null) {
            return;
        }
        int key = event.getButton() - 100;
        boolean attack = isBound(client.gameSettings.keyBindAttack, key);
        // A wrench moving a train sets it down on a curve, or calls the move off when sneaking.
        if (isBound(client.gameSettings.keyBindUseItem, key) && TrainRelocationClient.relocating()
            && client.player.getHeldItem(EnumHand.MAIN_HAND).getItem() == AllItems.WRENCH.get()) {
            PromptNetwork.sendToServer(new TrainRelocationPacket(selected.pos,
                new BezierTrackPointLocation(selected.target, selected.segment), true));
            client.player.swingArm(EnumHand.MAIN_HAND);
            event.setCanceled(true);
            return;
        }
        boolean wrench = isBound(client.gameSettings.keyBindUseItem, key)
            && client.player.isSneaking()
            && client.player.getHeldItem(EnumHand.MAIN_HAND).getItem() == AllItems.WRENCH.get();
        if (isBound(client.gameSettings.keyBindUseItem, key) && !client.player.isSneaking()
            && client.player.getHeldItem(EnumHand.MAIN_HAND).getItem()
                instanceof TrackTargetingBlockItem
            && client.world.getTileEntity(selected.pos) instanceof TrackBlockEntity track
            && track.getConnections().get(selected.target) != null) {
            PromptNetwork.sendToServer(new CurvedTrackSelectionPacket(selected.pos,
                selected.target, selected.segment, looksAlong(client.player,
                    track.getConnections().get(selected.target), selected.segment)));
            client.player.swingArm(EnumHand.MAIN_HAND);
            event.setCanceled(true);
            return;
        }
        if (!attack && !wrench) {
            return;
        }
        PromptNetwork.sendToServer(
            new CurvedTrackDestroyPacket(selected.pos, selected.target, selected.segment));
        client.player.swingArm(EnumHand.MAIN_HAND);
        selected = null;
        event.setCanceled(true);
    }

    private static boolean isBound(KeyBinding binding, int key) {
        return binding.getKeyCode() == key;
    }

    private static void outline(BezierConnection curve, int segment) {
        int from = Math.max(0, Math.min(segment - 1, curve.getSegmentCount() - 2));
        Vec3d[] previous = null;
        for (int i = from; i <= Math.min(from + 2, curve.getSegmentCount()); i++) {
            double t = curve.getSegmentT(i);
            Vec3d derivative = curve.getPosition(Math.min(1, t + 0.01D))
                .subtract(curve.getPosition(Math.max(0, t - 0.01D))).normalize();
            Vec3d side = curve.getNormal(t).crossProduct(derivative).scale(18 / 16.0D);
            Vec3d centre = curve.getPosition(t).add(0, 4 / 16.0D, 0);
            Vec3d[] edges = { centre.add(side), centre.subtract(side) };
            if (previous != null) {
                for (int edge = 0; edge < 2; edge++) {
                    Outliner.getInstance()
                        .showLine("curve_pick" + edge + "_" + (i - from), previous[edge],
                            edges[edge])
                        .colored(0xFFFFFF)
                        .lineWidth(1 / 32.0F);
                }
            }
            previous = edges;
        }
    }
}

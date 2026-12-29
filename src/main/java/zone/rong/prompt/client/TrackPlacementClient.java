/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.PlaceExtendedCurvePacket;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackBlockItem;
import zone.rong.prompt.content.trains.track.TrackPlacement;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Previews the track a click would lay, and says why when it cannot. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class TrackPlacementClient {

    private static final int VALID = 0x95CD41;
    private static final int INVALID = 0xEA5C2B;

    private TrackPlacementClient() {}

    public static boolean wantsLongCurve() {
        return Minecraft.getMinecraft().gameSettings.keyBindSprint.isKeyDown();
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getWorld().isRemote && event.getHand() == EnumHand.MAIN_HAND
            && event.getItemStack().getItem() instanceof TrackBlockItem && wantsLongCurve()) {
            PromptNetwork.sendToServer(new PlaceExtendedCurvePacket());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        RayTraceResult hit = client.objectMouseOver;
        if (event.phase != TickEvent.Phase.END || player == null || client.isGamePaused()
            || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        ItemStack stack = player.getHeldItemMainhand();
        if (!(stack.getItem() instanceof TrackBlockItem item) || !item.hasEffect(stack)) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        IBlockState state = client.world.getBlockState(pos);
        if (!TrackBlock.isTrack(state)) {
            if (!state.getBlock().isReplaceable(client.world, pos)) {
                pos = pos.offset(hit.sideHit);
            }
            state = ((TrackBlock) item.getBlock()).getStateForPlacement(client.world, pos,
                hit.sideHit, 0, 0, 0, 0, player);
        }

        TrackPlacement.Info info = TrackPlacement.tryConnect(client.world, player, pos, state,
            stack, wantsLongCurve(), false);
        if (info.valid) {
            player.sendStatusMessage(new TextComponentString(
                TextFormatting.GREEN + I18n.format("prompt.track.valid_connection")), true);
        } else if (info.message != null) {
            player.sendStatusMessage(new TextComponentString(
                (info.message.endsWith("second_point") ? TextFormatting.WHITE : TextFormatting.RED)
                    + I18n.format(info.message)), true);
        }
        outline(info);
        if (info.requiredTracks > 0 && !player.capabilities.isCreativeMode) {
            BlueprintOverlayRenderer.showCost(new ItemStack(item), info.requiredTracks,
                TrackPlacement.countTracks(player) >= info.requiredTracks);
        }
    }

    private static void outline(TrackPlacement.Info info) {
        if (info.end1 == null) {
            return;
        }
        int color = info.valid ? VALID : INVALID;
        rails("track_start", info.end1, info.axis1, info.normal1,
            info.valid ? info.extent1 : 0, color);
        rails("track_end", info.end2, info.axis2, info.normal2,
            info.valid ? info.extent2 : 0, color);

        BezierConnection curve = info.curve;
        if (curve == null) {
            return;
        }
        Vec3d[] previous = null;
        for (int i = 0; i <= curve.getSegmentCount(); i++) {
            double t = curve.getSegmentT(i);
            Vec3d derivative = curve.getPosition(Math.min(1, t + 0.01D))
                .subtract(curve.getPosition(Math.max(0, t - 0.01D))).normalize();
            Vec3d side = curve.getNormal(t).crossProduct(derivative).scale(15 / 16.0D);
            Vec3d centre = curve.getPosition(t).add(0, 4 / 16.0D, 0);
            Vec3d[] rails = { centre.add(side), centre.subtract(side) };
            if (previous != null) {
                for (int rail = 0; rail < 2; rail++) {
                    Outliner.getInstance()
                        .showLine("track_curve" + rail + "_" + i, previous[rail], rails[rail])
                        .colored(color)
                        .lineWidth(1 / 8.0F);
                }
            }
            previous = rails;
        }
    }

    private static void rails(String slot, Vec3d end, Vec3d axis, Vec3d normal, int extent,
                              int color) {
        Vec3d along = axis.normalize();
        Vec3d side = normal.crossProduct(along).scale(15 / 16.0D);
        Vec3d from = end.add(0, 4 / 16.0D, 0).subtract(along.scale(0.125D));
        Vec3d to = end.add(0, 4 / 16.0D, 0).add(axis.scale(extent));
        Outliner.getInstance().showLine(slot + "_left", from.add(side), to.add(side))
            .colored(color)
            .lineWidth(1 / 8.0F);
        Outliner.getInstance().showLine(slot + "_right", from.subtract(side), to.subtract(side))
            .colored(color)
            .lineWidth(1 / 8.0F);
    }
}

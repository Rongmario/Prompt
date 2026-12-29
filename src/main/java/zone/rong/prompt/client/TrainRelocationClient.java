/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.TrainRelocationPacket;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Outlines where a train being moved would stand on the track a player points at. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class TrainRelocationClient {

    private static final int INTERVAL = 4;

    private static List<Vec3d> wheels = List.of();

    private static boolean valid;

    /** How many more ticks the server's last answer holds for. */
    private static int fresh;

    private static int wait;

    private TrainRelocationClient() {}

    public static void show(List<Vec3d> shown, boolean allowed) {
        wheels = shown;
        valid = allowed;
        fresh = INTERVAL * 3;
    }

    /** Whether the server last said this player is moving a train. */
    static boolean relocating() {
        return fresh > 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.phase != TickEvent.Phase.END || player == null || client.isGamePaused()) {
            return;
        }
        if (player.isRiding() || player.getHeldItem(EnumHand.MAIN_HAND).getItem() != AllItems.WRENCH.get()) {
            fresh = 0;
            return;
        }

        CurvedTrackInteraction.Selection curve = CurvedTrackInteraction.selected();
        boolean onTrack = curve != null || client.objectMouseOver != null
            && client.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK
            && client.world.getBlockState(client.objectMouseOver.getBlockPos()).getBlock() instanceof ITrackBlock;
        if (!onTrack) {
            wheels = List.of();
        } else if (wait-- <= 0) {
            wait = INTERVAL;
            PromptNetwork.sendToServer(curve == null
                ? new TrainRelocationPacket(client.objectMouseOver.getBlockPos(), null, false)
                : new TrainRelocationPacket(curve.pos(),
                    new BezierTrackPointLocation(curve.target(), curve.segment()), false));
        }

        if (fresh > 0) {
            fresh--;
            for (int i = 0; i + 1 < wheels.size(); i++) {
                Outliner.getInstance()
                    .showLine("relocate" + i, wheels.get(i).add(0, 5 / 16.0D, 0), wheels.get(i + 1).add(0, 5 / 16.0D, 0))
                    .colored(valid ? 0x95CD41 : 0xEA5C2B)
                    .lineWidth(i % 2 == 1 ? 1 / 6.0F : 1 / 4.0F);
            }
        }
    }
}

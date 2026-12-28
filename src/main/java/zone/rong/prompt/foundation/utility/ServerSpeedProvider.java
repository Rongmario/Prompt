/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * How fast the server ticks next to this client, from 0 to 1. Movers the client runs ahead on its
 * own slow down by it, so that a lagging server does not keep pulling them back.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ServerSpeedProvider {

    private static final LerpedFloat MODIFIER = LerpedFloat.linear().startWithValue(1);

    private static int serverTimer;
    private static int clientTimer;
    private static boolean measuring;

    private ServerSpeedProvider() {}

    public static float get() {
        return MODIFIER.getValue();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ++serverTimer > KineticsConfig.TICKRATE_SYNC_TIMER) {
            PromptNetwork.sendToAll(new ServerSpeedPacket());
            serverTimer = 0;
        }
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) {
            return;
        }
        MODIFIER.tickChaser();
        clientTimer++;
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        measuring = false;
        MODIFIER.startWithValue(1);
    }

    /** One interval of server ticks has passed, over however many client ticks. */
    static void onSync() {
        if (measuring) {
            float ratio = (float) KineticsConfig.TICKRATE_SYNC_TIMER / Math.max(clientTimer, 1);
            MODIFIER.chase(Math.min(ratio, 1), 0.25, LerpedFloat.Chaser.EXP);
        }
        measuring = true;
        // Packets are handled before the tick that counts them.
        clientTimer = -1;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.ControlsThrottlePacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The wheel sets the throttle while the player drives a train. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class TrainControlsHandler {

    private TrainControlsHandler() {}

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.getDwheel() == 0 || player == null || client.currentScreen != null
            || !(player.getRidingEntity() instanceof CarriageContraptionEntity entity)
            || entity.getDriver() != player) {
            return;
        }
        PromptNetwork.sendToServer(new ControlsThrottlePacket(event.getDwheel() > 0));
        event.setCanceled(true);
    }
}

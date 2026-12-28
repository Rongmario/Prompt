/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.trains.TrainHonkPacket;
import net.minecraftforge.fml.common.gameevent.TickEvent;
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

    private static int honkCooldown;
    private static boolean honking;

    /** The sprint key sounds the train's whistle for as long as the driver holds it. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.phase != TickEvent.Phase.END || player == null) {
            return;
        }
        TrainHud.tick(client);
        boolean held = client.currentScreen == null && client.gameSettings.keyBindSprint.isKeyDown()
            && player.getRidingEntity() instanceof CarriageContraptionEntity entity
            && entity.getDriver() == player && entity.trainId != null
            && CarriageSounds.firstWhistle(CarriageSounds.carriagesOf(entity.world, entity.trainId)) != null;
        if (held) {
            if (honkCooldown-- <= 0) {
                PromptNetwork.sendToServer(new TrainHonkPacket(true));
                honkCooldown = 5;
                honking = true;
            }
        } else if (honking) {
            PromptNetwork.sendToServer(new TrainHonkPacket(false));
            honkCooldown = 0;
            honking = false;
        }
    }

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
        TrainHud.scroll(event.getDwheel() > 0);
        event.setCanceled(true);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * While a controller is active, the six movement keys are read as its keys and the player's own
 * movement is held back.
 *
 * <p>Create draws an overlay of the bound slots and uses its own key bindings. The movement keys
 * are used directly here, in the order forward, back, left, right, jump, sneak.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class LinkedControllerClientHandler {

    /** How often a held key is reported, in ticks. Well inside the server's 30 tick timeout. */
    private static final int PACKET_RATE = 5;

    private static boolean active;

    private static int packetCooldown;

    private static List<Integer> lastPressed = new ArrayList<>();

    private LinkedControllerClientHandler() {}

    public static void toggleActive() {
        active = !active;
        if (active) {
            return;
        }
        packetCooldown = 0;
        // A key still held goes back to moving the player.
        for (KeyBinding key : keys()) {
            KeyBinding.setKeyBindState(key.getKeyCode(), GameSettings.isKeyDown(key));
        }
        if (!lastPressed.isEmpty()) {
            PromptNetwork.sendToServer(new LinkedControllerInputPacket(lastPressed, false));
            lastPressed = new ArrayList<>();
        }
    }

    public static boolean isActive() {
        return active;
    }

    private static KeyBinding[] keys() {
        GameSettings settings = Minecraft.getMinecraft().gameSettings;
        return new KeyBinding[] { settings.keyBindForward, settings.keyBindBack,
            settings.keyBindLeft, settings.keyBindRight, settings.keyBindJump,
            settings.keyBindSneak };
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.player;
        if (player == null || minecraft.currentScreen != null || !isHoldingController(player)) {
            toggleActive();
            return;
        }
        if (packetCooldown > 0) {
            packetCooldown--;
        }

        KeyBinding[] keys = keys();
        List<Integer> pressed = new ArrayList<>();
        for (int slot = 0; slot < keys.length; slot++) {
            // The binding itself is held up below, so the key is asked for directly.
            if (GameSettings.isKeyDown(keys[slot])) {
                pressed.add(slot);
            }
            // The player stands still while the controller has the keys.
            KeyBinding.setKeyBindState(keys[slot].getKeyCode(), false);
        }

        List<Integer> released = new ArrayList<>(lastPressed);
        released.removeAll(pressed);
        if (!released.isEmpty()) {
            PromptNetwork.sendToServer(new LinkedControllerInputPacket(released, false));
        }
        List<Integer> added = new ArrayList<>(pressed);
        added.removeAll(lastPressed);
        if (!added.isEmpty()) {
            packetCooldown = PACKET_RATE;
            PromptNetwork.sendToServer(new LinkedControllerInputPacket(added, true));
        }
        if (!pressed.isEmpty() && packetCooldown == 0) {
            packetCooldown = PACKET_RATE;
            PromptNetwork.sendToServer(new LinkedControllerInputPacket(pressed, true));
        }
        lastPressed = pressed;
    }

    private static boolean isHoldingController(EntityPlayer player) {
        for (EnumHand hand : EnumHand.values()) {
            ItemStack held = player.getHeldItem(hand);
            if (held.getItem() instanceof LinkedControllerItem) {
                return true;
            }
        }
        return false;
    }
}

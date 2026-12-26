/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.client.LinkedControllerItemRenderer;
import zone.rong.prompt.AllSoundEvents;
import org.lwjgl.input.Keyboard;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.Arrays;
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

    public enum Mode {
        IDLE, ACTIVE, BIND
    }

    private static Mode mode = Mode.IDLE;

    private static int packetCooldown;

    private static List<Integer> lastPressed = new ArrayList<>();

    private static @Nullable BlockPos lectern;

    private static BlockPos binding = BlockPos.ORIGIN;

    private LinkedControllerClientHandler() {}

    public static Mode mode() {
        return mode;
    }

    /** The keys held, by the slot each drives. */
    public static List<Integer> pressed() {
        return lastPressed;
    }

    public static void toggleActive() {
        if (mode == Mode.IDLE) {
            mode = Mode.ACTIVE;
        } else {
            reset();
        }
    }

    public static void toggleBindMode(BlockPos link) {
        if (mode == Mode.IDLE) {
            mode = Mode.BIND;
            binding = link;
        } else {
            reset();
        }
    }

    /** Takes up or lets go of a lectern's controller as the server says who holds it. */
    public static void followLectern(BlockPos pos, @Nullable UUID before, @Nullable UUID now) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        UUID self = player.getUniqueID();
        if (self.equals(now) && !self.equals(before) && mode == Mode.IDLE) {
            mode = Mode.ACTIVE;
            lectern = pos;
        } else if (self.equals(before) && !self.equals(now) && pos.equals(lectern)) {
            reset();
        }
    }

    private static void reset() {
        mode = Mode.IDLE;
        packetCooldown = 0;
        // A key still held goes back to moving the player.
        for (KeyBinding key : keys()) {
            KeyBinding.setKeyBindState(key.getKeyCode(), GameSettings.isKeyDown(key));
        }
        if (!lastPressed.isEmpty()) {
            send(lastPressed, false);
            lastPressed = new ArrayList<>();
        }
        if (lectern != null) {
            PromptNetwork.sendToServer(new LecternControllerStopPacket(lectern));
            lectern = null;
        }
    }

    private static void send(List<Integer> slots, boolean down) {
        PromptNetwork.sendToServer(new LinkedControllerInputPacket(slots, down, lectern));
    }

    public static KeyBinding[] keys() {
        GameSettings settings = Minecraft.getMinecraft().gameSettings;
        return new KeyBinding[] { settings.keyBindForward, settings.keyBindBack,
            settings.keyBindLeft, settings.keyBindRight, settings.keyBindJump,
            settings.keyBindSneak };
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LinkedControllerItemRenderer.tick();
        if (mode == Mode.IDLE) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.player;
        if (player == null) {
            mode = Mode.IDLE;
            lectern = null;
            lastPressed = new ArrayList<>();
            return;
        }
        if (minecraft.currentScreen != null || player.isSpectator()
            || Keyboard.isKeyDown(Keyboard.KEY_ESCAPE)
            || lectern == null && !isHoldingController(player)
            || lectern != null && !(minecraft.world.getTileEntity(lectern)
                instanceof LecternControllerBlockEntity stand && stand.isUsedBy(player))) {
            reset();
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
        List<Integer> added = new ArrayList<>(pressed);
        added.removeAll(lastPressed);
        if (mode == Mode.BIND) {
            Outliner.getInstance()
                .showAABB("linkedControllerBind", minecraft.world.getBlockState(binding)
                    .getSelectedBoundingBox(minecraft.world, binding))
                .colored(0xB73C2D)
                .lineWidth(1 / 16.0F);
            if (!added.isEmpty()) {
                int slot = added.get(0);
                PromptNetwork.sendToServer(new LinkedControllerBindPacket(slot, binding));
                PromptLang.translate("linked_controller.key_bound", keys[slot].getDisplayName())
                    .sendStatus(player);
                reset();
            }
            return;
        }

        if (!released.isEmpty()) {
            send(released, false);
            click(player, 0.5F);
        }
        if (!added.isEmpty()) {
            packetCooldown = PACKET_RATE;
            send(added, true);
            click(player, 0.75F);
        }
        if (!pressed.isEmpty() && packetCooldown == 0) {
            packetCooldown = PACKET_RATE;
            send(pressed, true);
        }
        lastPressed = pressed;
    }

    private static void click(EntityPlayer player, float pitch) {
        AllSoundEvents.CONTROLLER_CLICK.playAt(player.world, player.getPosition(), 1.0F, pitch,
            true);
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || mode != Mode.BIND
            || minecraft.gameSettings.hideGUI) {
            return;
        }
        Object[] names = Arrays.stream(keys()).map(KeyBinding::getDisplayName).toArray();
        List<String> lines = new ArrayList<>();
        lines.add(TextFormatting.GOLD
            + PromptLang.translateDirect("linked_controller.bind_mode").getString());
        lines.addAll(minecraft.fontRenderer.listFormattedStringToWidth(
            PromptLang.translateDirect("linked_controller.press_keybind", names).getString(), 200));
        ScaledResolution screen = event.getResolution();
        GuiUtils.drawHoveringText(lines, screen.getScaledWidth() / 3 - 100,
            screen.getScaledHeight() - lines.size() * 10 - 24, screen.getScaledWidth(),
            screen.getScaledHeight(), -1, minecraft.fontRenderer);
    }

    private static boolean isHoldingController(EntityPlayer player) {
        for (EnumHand hand : EnumHand.values()) {
            if (player.getHeldItem(hand).getItem() instanceof LinkedControllerItem) {
                return true;
            }
        }
        return false;
    }
}

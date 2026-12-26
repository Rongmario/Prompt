/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Tells a click on a value box from a hold, and writes the hint over the hotbar.
 */
@SideOnly(Side.CLIENT)
public final class ValueSettingsClient {

    /** Ticks the button has to stay down for the board to open. */
    private static final int HOLD_TICKS = 5;

    private static BlockPos pos;
    private static int netId;
    private static EnumHand hand;
    private static EnumFacing side;
    private static int heldTicks;

    private static String[] tip;
    private static int tipTicks;
    private static int tipWarmup;

    private ValueSettingsClient() {}

    public static void press(BlockPos pressed, int behaviour, EnumHand with, EnumFacing face) {
        if (pressed.equals(pos)) {
            return;
        }
        pos = pressed.toImmutable();
        netId = behaviour;
        hand = with;
        side = face;
        heldTicks = 0;
    }

    static void tick() {
        tipWarmup = Math.max(0, tipWarmup - 1);
        tipTicks = Math.max(0, tipTicks - 1);
        if (pos == null) {
            return;
        }
        Minecraft client = Minecraft.getMinecraft();
        RayTraceResult hit = client.objectMouseOver;
        ValueSettingsBehaviour behaviour = client.world == null ? null : behaviourAt(client, pos);
        if (behaviour == null || !ValueSettingsInputHandler.canInteract(client.player)
            || hit == null || !pos.equals(hit.getBlockPos())) {
            pos = null;
            return;
        }
        if (!client.gameSettings.keyBindUseItem.isKeyDown()) {
            if (!behaviour.clientShortInteract(client.player, hand)) {
                PromptNetwork.sendToServer(ValueSettingsPacket.click(pos, netId, hand, side));
            }
            pos = null;
            return;
        }
        if (heldTicks++ < HOLD_TICKS) {
            return;
        }
        if (behaviour.acceptsValueSettings()) {
            client.displayGuiScreen(new ValueSettingsScreen(pos, netId, side,
                behaviour.createBoard(), behaviour.getValueSettings()));
            pos = null;
        }
    }

    private static ValueSettingsBehaviour behaviourAt(Minecraft client, BlockPos at) {
        if (client.world.getTileEntity(at) instanceof SmartBlockEntity blockEntity) {
            for (BlockEntityBehaviour behaviour : blockEntity.getAllBehaviours()) {
                if (behaviour instanceof ValueSettingsBehaviour settings
                    && settings.netId() == netId) {
                    return settings;
                }
            }
        }
        return null;
    }

    /** Shows the lines while this keeps being called, after a short delay. */
    static void showHoverTip(String[] lines) {
        // Called once a frame, so the warm up runs on frames and the fade on ticks.
        if (tipWarmup < 6) {
            tipWarmup += 2;
            return;
        }
        tipTicks = tipTicks == 0 ? 11 : Math.max(tipTicks, 6);
        tip = lines;
    }

    static void renderOverlay(ScaledResolution screen) {
        Minecraft client = Minecraft.getMinecraft();
        if (tipTicks == 0 || tip == null || client.currentScreen != null) {
            return;
        }
        float alpha = tipTicks > 5 ? (11 - tipTicks) / 5.0F : tipTicks / 5.0F;
        int packed = Math.max(4, (int) (Math.min(1.0F, alpha) * 255)) << 24;
        FontRenderer font = client.fontRenderer;
        int y = screen.getScaledHeight() - 75 - tip.length * 12;
        GlStateManager.enableBlend();
        for (int i = 0; i < tip.length; i++) {
            font.drawStringWithShadow(tip[i],
                (screen.getScaledWidth() - font.getStringWidth(tip[i])) / 2.0F, y,
                packed | (i == 0 ? 0xFBDC7D : 0xFFFFFF));
            y += 12;
        }
        GlStateManager.disableBlend();
    }
}

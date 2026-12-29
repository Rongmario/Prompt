/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerClientHandler;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerClientHandler.Mode;
import zone.rong.prompt.backport.animation.LerpedFloat;

/**
 * The controller in hand. While in use it lights up, its six buttons follow the keys, and the held
 * one tips towards the player.
 */
public class LinkedControllerItemRenderer extends CustomItemRenderer {

    private static final LerpedFloat EQUIP = LerpedFloat.linear().startWithValue(0);

    private static final LerpedFloat[] BUTTONS = new LerpedFloat[6];

    static {
        for (int i = 0; i < BUTTONS.length; i++) {
            BUTTONS[i] = LerpedFloat.linear().startWithValue(0);
        }
    }

    /** Where each button sits from the one before it, in pixels. */
    private static final int[][] LAYOUT =
        { { 2, 8 }, { 4, 0 }, { -2, 2 }, { 0, -4 }, { 5, 1 }, { 2, 0 } };

    public static void tick() {
        boolean active = LinkedControllerClientHandler.mode() != Mode.IDLE;
        EQUIP.chase(active ? 1 : 0, 0.2F, LerpedFloat.Chaser.EXP);
        EQUIP.tickChaser();
        List<Integer> pressed = LinkedControllerClientHandler.pressed();
        for (int i = 0; i < BUTTONS.length; i++) {
            BUTTONS[i].chase(active && pressed.contains(i) ? 1 : 0, 0.4F, LerpedFloat.Chaser.EXP);
            BUTTONS[i].tickChaser();
        }
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean inUse = LinkedControllerClientHandler.mode() != Mode.IDLE;
        boolean main = mc.player != null && stack == mc.player.getHeldItem(EnumHand.MAIN_HAND);
        boolean off = mc.player != null && stack == mc.player.getHeldItem(EnumHand.OFF_HAND);
        boolean firstPerson = this.firstPerson();
        boolean active = inUse && (main || off);

        GlStateManager.pushMatrix();
        if (active && firstPerson) {
            float equip = EQUIP.getValue(partialTicks);
            int side = this.transform == TransformType.FIRST_PERSON_LEFT_HAND ? -1 : 1;
            GlStateManager.translate(0, equip / 4, equip / 4 * side);
            GlStateManager.rotate(equip * -30 * side, 0, 1, 0);
            GlStateManager.rotate(equip * -30, 0, 0, 1);
        }
        this.draw(active, true, partialTicks);
        GlStateManager.popMatrix();
    }

    /** Draws the controller in the block sized space item models are made for. */
    void draw(boolean active, boolean depress, float partialTicks) {
        quads(active ? AllPartialModels.LINKED_CONTROLLER_POWERED.get() : this.base);
        if (!active) {
            return;
        }
        GlStateManager.pushMatrix();
        for (int i = 0; i < BUTTONS.length; i++) {
            GlStateManager.translate(LAYOUT[i][0] / 16.0F, 0, LAYOUT[i][1] / 16.0F);
            GlStateManager.pushMatrix();
            if (depress) {
                GlStateManager.translate(0, -0.75F / 16 * BUTTONS[i].getValue(partialTicks), 0);
            }
            quads(AllPartialModels.LINKED_CONTROLLER_BUTTON.get());
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }
}

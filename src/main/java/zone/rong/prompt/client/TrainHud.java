/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.TrainPromptPacket;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.utility.ColorHelper;

/** The speed bar, throttle mark, direction arrow and prompt plate shown to whoever drives a train. */
public final class TrainHud {

    private static final int PROMPT_TICKS = 30;
    private static final double THROTTLE_STEP = 1 / 18.0D;
    private static final int TEXT_COLOR = 0x544D45;

    private static final LerpedFloat displayedSpeed = LerpedFloat.linear();
    private static final LerpedFloat displayedThrottle = LerpedFloat.linear();
    private static final LerpedFloat displayedPromptSize = LerpedFloat.linear();

    private static float speed;
    private static double throttle = 1;

    /** Where the wheel has put the throttle, until the server says the same. */
    private static @Nullable Double edited;

    private static @Nullable ITextComponent prompt;
    private static int remaining = -1;
    private static int promptKeepAlive;

    private TrainHud() {}

    static void tick(Minecraft client) {
        if (promptKeepAlive > 0) {
            promptKeepAlive--;
        } else {
            prompt = null;
            remaining = -1;
        }
        String shown = line();
        displayedPromptSize.chase(shown == null ? 0 : client.fontRenderer.getStringWidth(shown) + 17,
            0.5D, LerpedFloat.Chaser.EXP);
        displayedPromptSize.tickChaser();

        float value = MathHelper.clamp(speed + 0.05F, 0, 1);
        displayedSpeed.chase((int) (value * 18) / 18.0F, 0.5D, LerpedFloat.Chaser.EXP);
        displayedSpeed.tickChaser();
        displayedThrottle.chase(edited != null ? edited : throttle, 0.75D, LerpedFloat.Chaser.EXP);
        displayedThrottle.tickChaser();
    }

    /** Moves the mark ahead of the server, which takes the same step. */
    static void scroll(boolean up) {
        double from = edited != null ? edited : throttle;
        edited = MathHelper.clamp(from + (up ? THROTTLE_STEP : -THROTTLE_STEP), THROTTLE_STEP, 1);
    }

    private static @Nullable String line() {
        if (remaining >= 0) {
            return "|".repeat(TrainPromptPacket.BAR);
        }
        return prompt == null ? null : prompt.getFormattedText();
    }

    static void render(ScaledResolution resolution, float partialTicks) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (client.gameSettings.hideGUI || player.isSpectator()
            || !(player.getRidingEntity() instanceof CarriageContraptionEntity carriage)
            || carriage.getDriver() != player) {
            return;
        }
        Entity viewer = client.getRenderViewEntity();
        Contraption contraption = carriage.getContraption();
        BlockPos controls = carriage.getControlsSeat();
        if (viewer == null || contraption == null || controls == null) {
            return;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(resolution.getScaledWidth() / 2 - 91, resolution.getScaledHeight() - 29, 0);
        GlStateManager.enableBlend();

        AllGuiTextures.TRAIN_HUD_FRAME.render(-2, 1);
        AllGuiTextures.TRAIN_HUD_SPEED_BG.render(0, 0);
        AllGuiTextures bar = AllGuiTextures.TRAIN_HUD_SPEED;
        part(bar, 0, bar.getStartX(), (int) (bar.getWidth() * displayedSpeed.getValue(partialTicks)));

        renderPrompt(client.fontRenderer, (int) displayedPromptSize.getValue(partialTicks));
        AllGuiTextures.TRAIN_HUD_DIRECTION.render(77, -20);

        AllGuiTextures marks = AllGuiTextures.TRAIN_HUD_THROTTLE;
        int closed = (int) (marks.getWidth() * (1 - displayedThrottle.getValue(partialTicks)));
        int open = marks.getWidth() - closed;
        part(marks, open, marks.getStartX() + open, closed);
        AllGuiTextures.TRAIN_HUD_THROTTLE_POINTER.render(Math.max(1, open) - 3, -2);

        renderDirection(player, viewer, carriage, contraption, controls);
        GlStateManager.popMatrix();
    }

    private static void part(AllGuiTextures sheet, int x, int startX, int width) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(sheet.location);
        Gui.drawModalRectWithCustomSizedTexture(x, 0, startX, sheet.getStartY(), width, sheet.getHeight(), 256, 256);
    }

    private static void renderPrompt(FontRenderer font, int size) {
        if (size <= 1) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(size / -2.0F + 91, -27, 0);
        AllGuiTextures.TRAIN_PROMPT_L.render(-3, 0);
        AllGuiTextures.TRAIN_PROMPT_R.render(size, 0);
        AllGuiTextures plate = AllGuiTextures.TRAIN_PROMPT;
        part(plate, 0, plate.getStartX() + 128 - size / 2, size);
        GlStateManager.popMatrix();

        String shown = line();
        if (shown == null || font.getStringWidth(shown) >= size - 10) {
            return;
        }
        float x = font.getStringWidth(shown) / -2.0F + 91;
        if (remaining < 0) {
            font.drawString(shown, x, -23, TEXT_COLOR, false);
        } else {
            boolean arrived = remaining == 0;
            String done = "|".repeat(TrainPromptPacket.BAR - remaining);
            font.drawString(done, x, -23, ColorHelper.mix(0x529915, 0xFFC244, remaining / (float) TrainPromptPacket.BAR), true);
            font.drawString("|".repeat(remaining), x + font.getStringWidth(done), -23,
                arrived ? 0x529915 : TEXT_COLOR, true);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** An arrow pointing where the train is being steered, as the driver faces it. */
    private static void renderDirection(EntityPlayerSP player, Entity viewer, CarriageContraptionEntity carriage,
                                        Contraption contraption, BlockPos controls) {
        boolean inverted = carriage.controlsReversed(contraption, controls);
        boolean reversing = player.movementInput.moveForward < 0;
        inverted ^= reversing;
        float steered = -45 * Math.signum(player.movementInput.moveStrafe);
        if (reversing) {
            steered = -steered;
        }
        float facing = MathHelper.wrapDegrees(carriage.yaw - viewer.rotationYaw) + (inverted ? -90 : 90);
        if (Math.abs(facing) < 60) {
            facing = 0;
        }
        float angle = 22.5F * Math.round((facing + steered) / 22.5F);
        arrow(91, -8, angle);
    }

    public static void update(float speed, double throttle) {
        TrainHud.speed = speed;
        TrainHud.throttle = throttle;
        if (edited != null && Math.abs(edited - throttle) < 1.0E-5D) {
            edited = null;
        }
    }

    public static void prompt(ITextComponent text) {
        prompt = text;
        remaining = -1;
        promptKeepAlive = PROMPT_TICKS;
    }

    public static void approaching(int remaining) {
        prompt = null;
        TrainHud.remaining = remaining;
        promptKeepAlive = PROMPT_TICKS;
    }

    /** A solid chevron, pointing up at an angle of zero and turning clockwise. */
    private static void arrow(float x, float y, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate(angle, 0, 0, 1);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        for (int[] point : new int[][] { { 0, -7 }, { -6, 3 }, { 0, 0 }, { 6, 3 } }) {
            buffer.pos(point[0], point[1], 0).color(0.9F, 0.9F, 0.9F, 1.0F).endVertex();
        }
        tessellator.draw();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A display board's cog and text. Only the board holding the text draws it, across the whole shape.
 */
@SideOnly(Side.CLIENT)
public final class FlapDisplayRenderer extends BlockEntityRenderer<FlapDisplayBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private static final int DEFAULT_COLOR = 0xD3C6BA;

    /** A block is 32 text units across, and each line is half a block tall. */
    private static final float SCALE = 1 / 32.0F;

    @Override
    public void render(FlapDisplayBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof FlapDisplayBlock)) {
            return;
        }
        EnumFacing facing = state.getValue(FlapDisplayBlock.HORIZONTAL_FACING);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.partialFacingVertical(AllPartialModels.SHAFTLESS_COGWHEEL, facing),
            blockEntity, facing.getAxis(),
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);
        if (!blockEntity.isController) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing))));
        // The top left corner of the flaps, sunk into the board's front.
        pose.translate(-0.5F, 0.5F, 0.5F - 3 / 16.0F);
        pose.scale(SCALE, -SCALE, SCALE);
        pose.translate(0.0F, 0.0F, 0.5F);
        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        pose.popPose();

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        float blockLight = OpenGlHelper.lastBrightnessX;
        float skyLight = OpenGlHelper.lastBrightnessY;
        boolean paused = !blockEntity.isSpeedRequirementFulfilled();
        float time = paused ? 0 : blockEntity.getWorld().getTotalWorldTime() % 24000 + partialTick;

        List<FlapDisplayLayout> lines = blockEntity.getLines();
        for (int line = 0; line < lines.size(); line++) {
            List<FlapDisplaySection> sections = lines.get(line).getSections();
            float width = 0;
            for (FlapDisplaySection section : sections) {
                width += advance(section);
            }
            boolean glowing = blockEntity.glowingLines[line];
            float light = glowing ? 240 : blockLight;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light,
                glowing ? 240 : skyLight);
            EnumDyeColor dye = blockEntity.colours[line];
            int colour = (glowing ? 0xF9000000 : 0xD9000000)
                | (dye == null ? DEFAULT_COLOR : colourOf(dye));
            float x = blockEntity.xSize * 16 - width / 2 + 1;
            for (int i = 0; i < sections.size(); i++) {
                FlapDisplaySection section = sections.get(i);
                if (section.singleFlap) {
                    drawCard(section, x, line * 16 + 4.5F, colour, (int) time, i);
                } else {
                    drawFlaps(section, x, line * 16 + 4.5F, colour, time, paused, line);
                }
                x += advance(section);
            }
        }

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight, skyLight);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static float advance(FlapDisplaySection section) {
        return section.size + (section.hasGap ? 8 : 1);
    }

    /** A section that turns as one card, showing other cards and their halves as it goes. */
    private static void drawCard(FlapDisplaySection section, float x, float y, int colour,
                                 int ticks, int index) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        boolean turning = section.spinning.length > 0 && section.spinning[0];
        String[] options = turning ? section.options() : null;
        String text = turning ? options[(ticks / 3 + index * 13) % options.length] : section.shown;
        int frame = ticks % 3;
        for (int i = 0; i < text.length(); i++) {
            char glyph = text.charAt(i);
            int glyphWidth = font.getCharWidth(glyph);
            int shade = colour;
            if (turning && frame != 1) {
                if (glyphWidth == 6) {
                    glyph = frame == 0 ? '-' : '_';
                }
                shade = dim(colour);
            }
            font.drawString(String.valueOf(glyph), x, y, shade, false);
            x += glyphWidth;
        }
    }

    /** A flap to each character, evenly spaced. */
    private static void drawFlaps(FlapDisplaySection section, float x, float y, int colour,
                                  float time, boolean paused, int line) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        float pitch = section.wideFlaps ? FlapDisplaySection.WIDE_MONOSPACE : FlapDisplaySection.MONOSPACE;
        for (int i = 0; i < section.shown.length(); i++, x += pitch) {
            char glyph = section.shown.charAt(i);
            int shade = colour;
            if (section.spinning[i]) {
                float speed = section.spinningTicks > 5 && section.spinningTicks < 20 ? 1.75F : 2.5F;
                float cycle = time / speed + i * 16.83F + line * 0.75F;
                String[] options = section.options();
                String option = options[(int) cycle % options.length];
                float partial = cycle % 1;
                glyph = paused || partial <= 0.5F ? option.charAt(0) : partial > 0.75F ? '_' : '-';
                shade = dim(colour);
            }
            font.drawString(String.valueOf(glyph), x + (pitch - font.getCharWidth(glyph)) / 2, y,
                shade, false);
        }
    }

    private static int dim(int colour) {
        return colour & 0xFF000000 | (colour & 0xFCFCFC) - ((colour & 0xFCFCFC) >> 2);
    }

    private static int colourOf(EnumDyeColor colour) {
        float[] components = colour.getColorComponentValues();
        return (int) (components[0] * 255) << 16 | (int) (components[1] * 255) << 8
            | (int) (components[2] * 255);
    }
}

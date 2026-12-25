/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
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
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A display board's cog and text. Only the board holding the text draws it, across the whole shape.
 */
@SideOnly(Side.CLIENT)
public final class FlapDisplayRenderer extends BlockEntityRenderer<FlapDisplayBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private static final int DEFAULT_COLOR = 0xFFFFFF;

    /** Each line is half a block tall, and the font is eight pixels. */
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
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();

        for (int line = 0; line < blockEntity.lines.size(); line++) {
            String text = blockEntity.lines.get(line);
            if (text.isEmpty()) {
                continue;
            }
            EnumDyeColor colour = line < blockEntity.colours.length
                ? blockEntity.colours[line] : null;
            int rgb = colour == null ? DEFAULT_COLOR : colourOf(colour);

            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf()
                .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing) + 180)));
            pose.translate(-0.5F + 2 / 16.0F, 0.5F - (line + 0.75F) / 2.0F,
                -0.5F - 1 / 64.0F);
            pose.scale(SCALE, -SCALE, SCALE);

            MATRIX.clear();
            pose.last().pose().get(MATRIX);
            GlStateManager.pushMatrix();
            GlStateManager.multMatrix(MATRIX);
            font.drawString(text, 0, 0, rgb, false);
            GlStateManager.popMatrix();
            pose.popPose();
        }

        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static int colourOf(EnumDyeColor colour) {
        float[] components = colour.getColorComponentValues();
        return (int) (components[0] * 255) << 16 | (int) (components[1] * 255) << 8
            | (int) (components[2] * 255);
    }
}

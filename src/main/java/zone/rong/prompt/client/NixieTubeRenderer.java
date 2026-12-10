/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The two digits glowing inside a nixie pair. Each is drawn twice, bright in front of a darker
 * copy, then mirrored so the tube reads from both sides.
 */
@SideOnly(Side.CLIENT)
public final class NixieTubeRenderer extends BlockEntityRenderer<NixieTubeBlockEntity> {

    private static final int BRIGHT_COLOR = 0xFFF1BE5A;

    private static final int DARK_COLOR = 0xFF6E3F0C;

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(NixieTubeBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof NixieTubeBlock)) {
            return;
        }
        NixieTubeBlock.Face face = state.getValue(NixieTubeBlock.FACE);
        float yRot = AngleHelper.horizontalAngle(state.getValue(NixieTubeBlock.FACING)) - 90;
        float zRot = face == NixieTubeBlock.Face.WALL ? -90
            : face == NixieTubeBlock.Face.CEILING ? 180 : 0;
        float height = face == NixieTubeBlock.Face.CEILING ? 5 / 16.0F : 3 / 16.0F;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(yRot)));
        pose.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(zRot)));

        pose.pushPose();
        pose.translate(-4 / 16.0F, 0.0F, 0.0F);
        drawTube(pose, blockEntity.getFirstCharacter(), height);
        pose.popPose();

        pose.pushPose();
        pose.translate(4 / 16.0F, 0.0F, 0.0F);
        drawTube(pose, blockEntity.getSecondCharacter(), height);
        pose.popPose();

        pose.popPose();
    }

    private static void drawTube(PoseStack pose, String character, float height) {
        if (character.isEmpty()) {
            return;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        float scale = 1 / 20.0F / 16.0F * 16.0F;
        float charWidth = font.getStringWidth(character);
        float shadowOffset = 0.5F;

        for (boolean mirrored : new boolean[] {false, true}) {
            pose.pushPose();
            pose.scale(mirrored ? -scale : scale, -scale, scale);
            pose.translate((charWidth - shadowOffset) / -2.0F, -height * 16.0F, 0.0F);
            drawString(pose, font, character, mirrored ? DARK_COLOR : BRIGHT_COLOR);
            pose.pushPose();
            pose.translate(shadowOffset, shadowOffset, -1.0F);
            drawString(pose, font, character, DARK_COLOR);
            pose.popPose();
            pose.popPose();
        }
    }

    private static void drawString(PoseStack pose, FontRenderer font, String text, int color) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        font.drawString(text, 0, 0, color, false);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.logistics.chute.ChuteBlock;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;

/**
 * The item falling through a windowed chute. A solid chute hides its contents, so only the
 * windowed shape draws anything.
 */
@SideOnly(Side.CLIENT)
public final class ChuteRenderer extends BlockEntityRenderer<ChuteBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(ChuteBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (blockEntity.getItem().isEmpty()) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof ChuteBlock)
            || state.getValue(ChuteBlock.FACING) != EnumFacing.DOWN
            || state.getValue(ChuteBlock.SHAPE) != ChuteBlock.Shape.WINDOW) {
            return;
        }

        float itemPosition = blockEntity.itemPosition.getValue(partialTick);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.translate(0.0F, -0.5F + itemPosition, 0.0F);
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateX((float) Math.toRadians(itemPosition * 180))
            .rotateY((float) Math.toRadians(itemPosition * 180)));

        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(blockEntity.getItem(), ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.popMatrix();

        pose.popPose();
    }
}

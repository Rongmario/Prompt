/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The item a placard is showing, flat against its frame.
 */
@SideOnly(Side.CLIENT)
public final class PlacardRenderer extends BlockEntityRenderer<PlacardBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(PlacardBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack held = blockEntity.getHeldItem();
        if (held.isEmpty()) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof PlacardBlock)) {
            return;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(
            AngleHelper.horizontalAngle(state.getValue(PlacardBlock.FACING)) + 180)));
        pose.translate(0, 0, -5 / 16.0F);
        pose.scale(0.5F, 0.5F, 0.5F);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(held, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        pose.popPose();
    }
}

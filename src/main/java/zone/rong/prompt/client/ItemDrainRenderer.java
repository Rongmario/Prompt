/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;

/**
 * The container lying on the grate, and the fluid the drain has taken out of it.
 */
@SideOnly(Side.CLIENT)
public final class ItemDrainRenderer extends BlockEntityRenderer<ItemDrainBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(ItemDrainBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        FluidStack fluid = blockEntity.getRenderedFluid();
        if (fluid != null && fluid.amount > 0) {
            FluidCuboid.render(pose, fluid, packedLight,
                2 / 16.0F, 2 / 16.0F, 2 / 16.0F, 14 / 16.0F, 12 / 16.0F, 14 / 16.0F);
        }

        ItemStack held = blockEntity.getHeldItem();
        if (held.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 14 / 16.0F, 0.5F);
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90)));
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

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;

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
            float top = 2 / 16.0F + 9 / 16.0F * fluid.amount / ItemDrainBlockEntity.CAPACITY;
            FluidCuboid.render(pose, fluid, packedLight,
                2 / 16.0F, 2 / 16.0F, 2 / 16.0F, 14 / 16.0F, top, 14 / 16.0F);
        }

        TransportedItemStack held = blockEntity.getTransported();
        if (held == null) {
            return;
        }
        // The item rolls in from the side behind it and out of the one ahead.
        EnumFacing direction = held.insertedFrom;
        float position = held.prevBeltPosition + (held.beltPosition - held.prevBeltPosition) * partialTick;
        float along = position - 0.5F;
        pose.pushPose();
        pose.translate(0.5F + direction.getXOffset() * along, 14 / 16.0F, 0.5F + direction.getZOffset() * along);
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90)));
        pose.scale(0.5F, 0.5F, 0.5F);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(held.stack, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        pose.popPose();
    }
}

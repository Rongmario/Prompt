/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;

/**
 * The ingredients turning above the basin, and the surface of what it holds.
 *
 * <p>Create draws the fluid through Flywheel's fluid renderer, which knows the whole box. This
 * draws the top face only, which is all that is visible through the opening, straight to the fixed
 * pipeline. See {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
public final class BasinRenderer extends BlockEntityRenderer<BasinBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    /** Where the fluid starts and how far it can climb, in blocks. */
    private static final float FLUID_FLOOR = 2.0F / 16.0F;
    private static final float FLUID_RANGE = 12.0F / 16.0F;

    /** The two tanks of one behaviour pool into one surface, so this is the pair's capacity. */
    private static final float TOTAL_CAPACITY = 2000.0F;

    @Override
    public void render(BasinBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        this.renderFluid(blockEntity, partialTick, pose, packedLight);
        this.renderItems(blockEntity, partialTick, pose, packedLight);
    }

    private void renderFluid(BasinBlockEntity blockEntity, float partialTick, PoseStack pose,
                             int packedLight) {
        FluidStack fluid = null;
        for (TankSegment segment : blockEntity.getInputTanks().getTanks()) {
            if (segment.getRenderedFluid() != null) {
                fluid = segment.getRenderedFluid();
                break;
            }
        }
        if (fluid == null) {
            for (TankSegment segment : blockEntity.getOutputTanks().getTanks()) {
                if (segment.getRenderedFluid() != null) {
                    fluid = segment.getRenderedFluid();
                    break;
                }
            }
        }
        if (fluid == null) {
            return;
        }

        float units = blockEntity.getTotalFluidUnits(partialTick);
        if (units < 1) {
            return;
        }

        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(fluid.getFluid().getStill(fluid).toString());
        float height = FLUID_FLOOR + Math.min(units / TOTAL_CAPACITY, 1.0F) * FLUID_RANGE;
        int colour = fluid.getFluid().getColor(fluid);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        BufferBuilder builder = Tessellator.getInstance().getBuffer();
        builder.begin(7, DefaultVertexFormats.BLOCK);
        quad(builder, height, sprite, colour, packedLight);
        Tessellator.getInstance().draw();

        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void quad(BufferBuilder builder, float height, TextureAtlasSprite sprite, int colour,
                             int packedLight) {
        float min = 2.0F / 16.0F;
        float max = 14.0F / 16.0F;
        int red = (colour >> 16) & 0xFF;
        int green = (colour >> 8) & 0xFF;
        int blue = colour & 0xFF;
        int alpha = (colour >>> 24) == 0 ? 0xFF : (colour >>> 24);
        int sky = packedLight / 65536;
        int block = packedLight % 65536;

        float u0 = sprite.getInterpolatedU(2);
        float u1 = sprite.getInterpolatedU(14);
        float v0 = sprite.getInterpolatedV(2);
        float v1 = sprite.getInterpolatedV(14);

        builder.pos(min, height, min).color(red, green, blue, alpha).tex(u0, v0).lightmap(sky, block)
            .endVertex();
        builder.pos(min, height, max).color(red, green, blue, alpha).tex(u0, v1).lightmap(sky, block)
            .endVertex();
        builder.pos(max, height, max).color(red, green, blue, alpha).tex(u1, v1).lightmap(sky, block)
            .endVertex();
        builder.pos(max, height, min).color(red, green, blue, alpha).tex(u1, v0).lightmap(sky, block)
            .endVertex();
    }

    /**
     * The ingredients ride in a ring that turns while the machine above is working.
     */
    private void renderItems(BasinBlockEntity blockEntity, float partialTick, PoseStack pose,
                             int packedLight) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < blockEntity.getInputInventory().getSlots(); slot++) {
            ItemStack stack = blockEntity.getInputInventory().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        for (int slot = 0; slot < blockEntity.getOutputInventory().getSlots(); slot++) {
            ItemStack stack = blockEntity.getOutputInventory().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        if (stacks.isEmpty()) {
            return;
        }

        float spin = blockEntity.ingredientRotation.getValue(partialTick);
        float step = 360.0F / stacks.size();
        float radius = stacks.size() == 1 ? 0.0F : 0.25F;

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        for (int index = 0; index < stacks.size(); index++) {
            double angle = Math.toRadians(spin + step * index);
            pose.pushPose();
            pose.translate(0.5F + (float) Math.sin(angle) * radius, 0.75F,
                0.5F + (float) Math.cos(angle) * radius);
            pose.scale(0.375F, 0.375F, 0.375F);
            pose.mulPose(new Quaternionf().rotateY((float) -angle));
            drawItem(pose, stacks.get(index), packedLight);
            pose.popPose();
        }

        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private static void drawItem(PoseStack pose, ItemStack stack, int packedLight) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);

        Minecraft.getMinecraft().getRenderItem()
            .renderItem(stack, ItemCameraTransforms.TransformType.FIXED);

        GlStateManager.popMatrix();
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.vecmath.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;

/** An item drawn by hand, so that parts of its model can move. */
@SideOnly(Side.CLIENT)
public abstract class CustomItemRenderer extends TileEntityItemStackRenderer {

    /** The item's own model. */
    protected IBakedModel base;

    /** Where the item is being drawn, as of the latest draw. */
    protected TransformType transform = TransformType.NONE;

    /** Stands in for the item's model so that drawing it comes here. */
    public IBakedModel wrap(IBakedModel model) {
        this.base = model;
        return new BakedModelWrapper<>(model) {
            @Override
            public boolean isBuiltInRenderer() {
                return true;
            }

            @Override
            public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType type) {
                CustomItemRenderer.this.transform = type;
                return Pair.of(this, this.originalModel.handlePerspective(type).getRight());
            }
        };
    }

    protected boolean firstPerson() {
        return this.transform == TransformType.FIRST_PERSON_RIGHT_HAND
            || this.transform == TransformType.FIRST_PERSON_LEFT_HAND;
    }

    /** Draws a model in the block sized space item models are made for. */
    protected static void quads(IBakedModel model) {
        if (model == null) {
            return;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.ITEM);
        for (EnumFacing side : EnumFacing.VALUES) {
            for (BakedQuad quad : model.getQuads(null, side, 0)) {
                LightUtil.renderQuadColor(buffer, quad, -1);
            }
        }
        for (BakedQuad quad : model.getQuads(null, null, 0)) {
            LightUtil.renderQuadColor(buffer, quad, -1);
        }
        tessellator.draw();
    }

    /**
     * Draws a part that shines by its own light.
     *
     * @param light from dark at 0 to full bright at 15
     */
    protected static void glow(IBakedModel model, float light) {
        float x = OpenGlHelper.lastBrightnessX;
        float y = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light * 16, Math.max(light, 4) * 16);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        quads(model);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }
}

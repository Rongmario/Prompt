/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.element;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.foundation.gui.ScreenElement;

/**
 * An item, block state or partial model drawn into a screen with a position, scale and rotation.
 * A scale of 1 draws an item at its usual 16 pixels, and draws a block one pixel wide, so blocks
 * are scaled by their width in pixels.
 */
@SideOnly(Side.CLIENT)
public final class GuiGameElement {

    private GuiGameElement() {}

    public static Builder of(ItemStack stack) {
        return new ItemBuilder(stack);
    }

    public static Builder of(IBlockState state) {
        return new ModelBuilder(
            Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state), state);
    }

    public static Builder of(PartialModel partial) {
        return new ModelBuilder(partial.get(), null);
    }

    public abstract static class Builder implements ScreenElement {

        private float x;
        private float y;
        private float z;
        private Vec3d local = Vec3d.ZERO;
        private float scale = 1;
        private float xRot;
        private float yRot;
        private float zRot;
        protected Vec3d rotationOffset = Vec3d.ZERO;
        protected int color = 0xFFFFFFFF;

        public Builder at(float x, float y) {
            return this.at(x, y, 0);
        }

        public Builder at(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        /** An offset in scaled units. */
        public Builder atLocal(double x, double y, double z) {
            this.local = new Vec3d(x, y, z);
            return this;
        }

        public Builder rotate(float xRot, float yRot, float zRot) {
            this.xRot = xRot;
            this.yRot = yRot;
            this.zRot = zRot;
            return this;
        }

        public Builder rotateBlock(float xRot, float yRot, float zRot) {
            this.rotationOffset = new Vec3d(0.5, 0.5, 0.5);
            return this.rotate(xRot, yRot, zRot);
        }

        public Builder withRotationOffset(Vec3d offset) {
            this.rotationOffset = offset;
            return this;
        }

        public Builder scale(float scale) {
            this.scale = scale;
            return this;
        }

        public Builder color(int argb) {
            this.color = argb;
            return this;
        }

        @Override
        public void render(int x, int y) {
            this.at(x, y).render();
        }

        public void render() {
            GlStateManager.pushMatrix();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableDepth();
            GlStateManager.enableBlend();
            GlStateManager.enableRescaleNormal();
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.translate(this.x, this.y, this.z + 100);
            GlStateManager.scale(this.scale, this.scale, this.scale);
            GlStateManager.translate(this.local.x, this.local.y, this.local.z);
            this.draw();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
        }

        protected abstract void draw();

        protected void applyRotation() {
            GlStateManager.translate(this.rotationOffset.x, this.rotationOffset.y, this.rotationOffset.z);
            GlStateManager.rotate(this.zRot, 0, 0, 1);
            GlStateManager.rotate(this.xRot, 1, 0, 0);
            GlStateManager.rotate(this.yRot, 0, 1, 0);
            GlStateManager.translate(-this.rotationOffset.x, -this.rotationOffset.y,
                -this.rotationOffset.z);
        }
    }

    private static final class ItemBuilder extends Builder {

        private final ItemStack stack;

        private ItemBuilder(ItemStack stack) {
            this.stack = stack;
            this.rotationOffset = new Vec3d(8, 8, 0);
        }

        @Override
        protected void draw() {
            this.applyRotation();
            // The item renderer adds a depth of 100 of its own.
            GlStateManager.translate(0, 0, -100);
            RenderItem renderer = Minecraft.getMinecraft().getRenderItem();
            renderer.renderItemAndEffectIntoGUI(this.stack, 0, 0);
        }
    }

    private static final class ModelBuilder extends Builder {

        private final IBakedModel model;
        private final @Nullable IBlockState state;

        private ModelBuilder(IBakedModel model, @Nullable IBlockState state) {
            this.model = model;
            this.state = state;
        }

        @Override
        protected void draw() {
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.scale(1, -1, 1);
            this.applyRotation();

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
            for (EnumFacing side : EnumFacing.VALUES) {
                this.put(buffer, this.model.getQuads(this.state, side, 0));
            }
            this.put(buffer, this.model.getQuads(this.state, null, 0));
            tessellator.draw();
        }

        private void put(BufferBuilder buffer, Iterable<BakedQuad> quads) {
            for (BakedQuad quad : quads) {
                int argb = this.color;
                if (this.state != null && quad.hasTintIndex()) {
                    int tint = Minecraft.getMinecraft().getBlockColors()
                        .colorMultiplier(this.state, null, null, quad.getTintIndex());
                    argb = argb & 0xFF000000 | tint & 0xFFFFFF;
                }
                LightUtil.renderQuadColor(buffer, quad, argb);
            }
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.PoseStack;

/**
 * A box of fluid, drawn straight to the fixed pipeline. Create draws its fluids through Flywheel,
 * which Prompt has no equivalent of, so the tanks, spouts and drains share this.
 */
@SideOnly(Side.CLIENT)
public final class FluidCuboid {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private FluidCuboid() {}

    /** Draws the fluid between the two corners, in block space. */
    public static void render(PoseStack pose, FluidStack fluid, int packedLight,
                              float minX, float minY, float minZ,
                              float maxX, float maxY, float maxZ) {
        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(fluid.getFluid().getStill(fluid).toString());
        int colour = fluid.getFluid().getColor(fluid);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().getTextureManager()
            .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        BufferBuilder builder = Tessellator.getInstance().getBuffer();
        builder.begin(7, DefaultVertexFormats.BLOCK);
        box(builder, sprite, colour, packedLight, minX, minY, minZ, maxX, maxY, maxZ);
        Tessellator.getInstance().draw();

        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /**
     * Draws the half of a pipe's run between its centre and one side, as far as the fluid has
     * crept. Inbound fluid comes from the side, outbound fluid heads for it.
     *
     * @param cap whether to close off the leading end
     */
    public static void stream(PoseStack pose, FluidStack fluid, int packedLight, EnumFacing side,
                              float radius, float progress, boolean inbound, boolean cap) {
        EnumFacing flowing = inbound ? side.getOpposite() : side;
        float yMax = inbound ? 0.5F : 0;
        float yMin = yMax - progress * 0.5F;

        TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
        TextureAtlasSprite flow = atlas.getAtlasSprite(fluid.getFluid().getFlowing(fluid).toString());
        TextureAtlasSprite still = atlas.getAtlasSprite(fluid.getFluid().getStill(fluid).toString());
        int colour = fluid.getFluid().getColor(fluid);
        int red = (colour >> 16) & 0xFF;
        int green = (colour >> 8) & 0xFF;
        int blue = colour & 0xFF;
        int alpha = (colour >>> 24) == 0 ? 0xFF : (colour >>> 24);
        // A glowing fluid lights itself.
        int sky = packedLight >>> 16;
        int block = Math.max(packedLight & 0xFFFF, fluid.getFluid().getLuminosity(fluid) << 4);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotationTo(0, -1, 0,
            flowing.getXOffset(), flowing.getYOffset(), flowing.getZOffset()));
        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        pose.popPose();

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        BufferBuilder builder = Tessellator.getInstance().getBuffer();
        builder.begin(7, DefaultVertexFormats.BLOCK);

        // A flowing sprite covers two blocks each way.
        float u0 = flow.getInterpolatedU(4 - radius * 8);
        float u1 = flow.getInterpolatedU(4 + radius * 8);
        float v0 = flow.getInterpolatedV((0.5F - yMax) * 8);
        float v1 = flow.getInterpolatedV((0.5F - yMin) * 8);
        float r = radius;
        quad(builder, red, green, blue, alpha, sky, block, u0, v1, u1, v0,
            -r, yMin, -r, -r, yMax, -r, r, yMax, -r, r, yMin, -r);
        quad(builder, red, green, blue, alpha, sky, block, u0, v1, u1, v0,
            r, yMin, r, r, yMax, r, -r, yMax, r, -r, yMin, r);
        quad(builder, red, green, blue, alpha, sky, block, u0, v1, u1, v0,
            -r, yMin, r, -r, yMax, r, -r, yMax, -r, -r, yMin, -r);
        quad(builder, red, green, blue, alpha, sky, block, u0, v1, u1, v0,
            r, yMin, -r, r, yMax, -r, r, yMax, r, r, yMin, r);
        if (cap) {
            quad(builder, red, green, blue, alpha, sky, block,
                still.getInterpolatedU(8 - radius * 16), still.getInterpolatedV(8 - radius * 16),
                still.getInterpolatedU(8 + radius * 16), still.getInterpolatedV(8 + radius * 16),
                -r, yMin, -r, r, yMin, -r, r, yMin, r, -r, yMin, r);
        }

        Tessellator.getInstance().draw();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void box(BufferBuilder builder, TextureAtlasSprite sprite, int colour,
                            int packedLight, float minX, float minY, float minZ,
                            float maxX, float maxY, float maxZ) {
        int red = (colour >> 16) & 0xFF;
        int green = (colour >> 8) & 0xFF;
        int blue = colour & 0xFF;
        int alpha = (colour >>> 24) == 0 ? 0xFF : (colour >>> 24);
        int sky = packedLight / 65536;
        int block = packedLight % 65536;

        float u0 = sprite.getInterpolatedU(1);
        float u1 = sprite.getInterpolatedU(15);
        float v0 = sprite.getInterpolatedV(1);
        float v1 = sprite.getInterpolatedV(15);

        // top
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ);
        // bottom
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ);
        // north
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ);
        // south
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, minX, minY, maxZ);
        // west
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, minX, minY, minZ);
        // east
        quad(builder, red, green, blue, alpha, sky, block, u0, v0, u1, v1,
            maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ);
    }

    private static void quad(BufferBuilder builder, int red, int green, int blue, int alpha,
                             int sky, int block, float u0, float v0, float u1, float v1,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        builder.pos(x0, y0, z0).color(red, green, blue, alpha).tex(u0, v0)
            .lightmap(sky, block).endVertex();
        builder.pos(x1, y1, z1).color(red, green, blue, alpha).tex(u0, v1)
            .lightmap(sky, block).endVertex();
        builder.pos(x2, y2, z2).color(red, green, blue, alpha).tex(u1, v1)
            .lightmap(sky, block).endVertex();
        builder.pos(x3, y3, z3).color(red, green, blue, alpha).tex(u1, v0)
            .lightmap(sky, block).endVertex();
    }
}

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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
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

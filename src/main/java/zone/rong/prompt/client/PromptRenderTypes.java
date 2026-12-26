/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.backport.render.RenderType;

@SideOnly(Side.CLIENT)
public final class PromptRenderTypes {

    /**
     * Cutout geometry read out of the block atlas, which is where a partial model's textures are
     * stitched. Mipmaps stay on, so a belt seen from across a base does not shimmer.
     */
    public static final RenderType BLOCK_CUTOUT_LIT = RenderType.builder("prompt:block_cutout_lit")
        .format(DefaultVertexFormats.BLOCK)
        .mode(GL11.GL_QUADS)
        .bufferSize(0x40000)
        .texture(TextureMap.LOCATION_BLOCKS_TEXTURE, false, true)
        .alphaThreshold(0.1F)
        .lightmap()
        .order(0)
        .build();

    /**
     * Translucent geometry from the block atlas, for a structure carrying glass or water.
     *
     * <p>Not depth sorted. The batch is drawn in one go at the end of the frame, so two translucent
     * faces of the same structure can draw in the wrong order.
     */
    public static final RenderType BLOCK_TRANSLUCENT_LIT = RenderType.builder("prompt:block_translucent_lit")
        .format(DefaultVertexFormats.BLOCK)
        .mode(GL11.GL_QUADS)
        .bufferSize(0x20000)
        .texture(TextureMap.LOCATION_BLOCKS_TEXTURE, false, true)
        .blend(RenderType.Blend.TRANSLUCENT)
        .lightmap()
        .order(1)
        .build();

    /** Glows drawn from the block atlas, which add their light to what is behind them. */
    public static final RenderType BLOCK_ADDITIVE_LIT = RenderType.builder("prompt:block_additive_lit")
        .format(DefaultVertexFormats.BLOCK)
        .mode(GL11.GL_QUADS)
        .bufferSize(0x4000)
        .texture(TextureMap.LOCATION_BLOCKS_TEXTURE, false, true)
        .blend(RenderType.Blend.ADDITIVE)
        .noDepthWrite()
        .lightmap()
        .order(2)
        .build();

    /**
     * A scroll sheet bound on its own, outside the block atlas. One per sheet, so belts sharing a
     * sheet still batch into one draw.
     */
    private static final Map<ResourceLocation, RenderType> SHEETS = new HashMap<>();

    private PromptRenderTypes() {}

    public static RenderType sheet(ResourceLocation texture) {
        return SHEETS.computeIfAbsent(texture, location -> RenderType.builder("prompt:sheet/" + location)
            .format(DefaultVertexFormats.BLOCK)
            .mode(GL11.GL_QUADS)
            .bufferSize(0x40000)
            .texture(location)
            .alphaThreshold(0.1F)
            .lightmap()
            .order(0)
            .build());
    }
}

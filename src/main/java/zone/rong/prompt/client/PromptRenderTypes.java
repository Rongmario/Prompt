/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
     * Cutout geometry lit by the world, which is what most of Create's own renderers want.
     */
    public static final RenderType CUTOUT_LIT = RenderType.builder("prompt:cutout_lit")
        .format(DefaultVertexFormats.BLOCK)
        .mode(GL11.GL_QUADS)
        .bufferSize(0x10000)
        .texture(new ResourceLocation("create", "textures/block/axis_top.png"))
        .alphaThreshold(0.1F)
        .lightmap()
        .order(0)
        .build();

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

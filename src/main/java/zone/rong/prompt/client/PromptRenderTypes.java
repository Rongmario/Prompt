/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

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

    private PromptRenderTypes() {}
}

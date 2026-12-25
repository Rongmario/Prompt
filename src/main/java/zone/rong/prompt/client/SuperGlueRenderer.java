/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;

/** Glue draws nothing of its own. Without this, vanilla draws its box solid white. */
@SideOnly(Side.CLIENT)
public final class SuperGlueRenderer extends Render<SuperGlueEntity> {

    public SuperGlueRenderer(RenderManager manager) {
        super(manager);
    }

    @Override
    public boolean shouldRender(SuperGlueEntity glue, ICamera camera, double x, double y, double z) {
        return false;
    }

    @Override
    protected ResourceLocation getEntityTexture(SuperGlueEntity glue) {
        return null;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Arcs spreading out of a link, one frame a tick. */
@SideOnly(Side.CLIENT)
public final class WiFiParticle extends Particle {

    private static final int FRAMES = 16;

    WiFiParticle(World world, double x, double y, double z, boolean downward) {
        super(world, x, y, z);
        this.particleMaxAge = FRAMES;
        // A negative scale turns the quad half way round, which points the arcs down.
        this.particleScale = downward ? -5 : 5;
        this.setParticleTexture(frame(0));
    }

    static ResourceLocation texture(int frame) {
        return new ResourceLocation("create", "particle/wifi_" + frame);
    }

    static int frames() {
        return FRAMES;
    }

    private static TextureAtlasSprite frame(int index) {
        return Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(texture(index).toString());
    }

    @Override
    public void onUpdate() {
        if (this.particleAge >= this.particleMaxAge - 1) {
            this.setExpired();
            return;
        }
        this.setParticleTexture(frame(++this.particleAge));
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        return 0xF000F0;
    }
}

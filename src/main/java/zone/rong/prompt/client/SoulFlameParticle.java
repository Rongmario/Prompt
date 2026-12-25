/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleFlame;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** The blue flame of soul fire, which 1.12.2 does not have. */
@SideOnly(Side.CLIENT)
public final class SoulFlameParticle extends ParticleFlame {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("textures/particle/soul_fire_flame.png");

    /** Covers the whole file. The texture is too small to share the block atlas and its mipmaps. */
    private static final TextureAtlasSprite WHOLE = new TextureAtlasSprite("soul_fire_flame") {};

    static {
        WHOLE.setIconWidth(8);
        WHOLE.setIconHeight(8);
        WHOLE.initSprite(8, 8, 0, 0, false);
    }

    private SoulFlameParticle(World world, double x, double y, double z, double motionX,
                              double motionY, double motionZ) {
        super(world, x, y, z, motionX, motionY, motionZ);
        this.particleTexture = WHOLE;
    }

    public static void spawn(World world, double x, double y, double z, double motionX,
                             double motionY, double motionZ) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new SoulFlameParticle(world, x, y, z, motionX, motionY, motionZ));
    }

    /** The parent's constructor picks a cell of the particle sheet, which layer 3 does not use. */
    @Override
    public void setParticleTextureIndex(int index) {}

    @Override
    public int getFXLayer() {
        return 3;
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity viewer, float partialTicks,
                               float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        super.renderParticle(buffer, viewer, partialTicks, rotationX, rotationZ, rotationYZ,
            rotationXY, rotationXZ);
        Tessellator.getInstance().draw();
    }
}

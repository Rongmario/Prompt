/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A jet of steam, drawn as crossed planes that point the way it blows.
 */
@SideOnly(Side.CLIENT)
public final class SteamJetParticle extends Particle {

    static final int FRAMES = 23;

    private static final float SIZE = 0.375F;

    private final float yaw;
    private final float pitch;
    private final float roll;

    private SteamJetParticle(World world, Vec3d at, Vec3d motion) {
        super(world, at.x, at.y, at.z);
        this.particleMaxAge = 21;
        this.yaw = (float) (Math.atan2(motion.x, motion.z) - Math.PI);
        this.pitch = (float) (Math.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z))
            - Math.PI / 2);
        this.roll = (float) (this.rand.nextFloat() * Math.PI * 2);
        this.frame();
    }

    public static void spawn(World world, Vec3d at, Vec3d motion) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new SteamJetParticle(world, at, motion));
    }

    static ResourceLocation sprite(int frame) {
        return new ResourceLocation("create", "particle/steam_jet_" + frame);
    }

    private void frame() {
        this.setParticleTexture(Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(sprite(this.particleAge * (FRAMES - 1) / this.particleMaxAge).toString()));
    }

    @Override
    public void onUpdate() {
        if (++this.particleAge >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        this.frame();
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity viewer, float partialTicks,
                               float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        float x = (float) (this.posX - interpPosX);
        float y = (float) (this.posY - interpPosY);
        float z = (float) (this.posZ - interpPosZ);
        float u0 = this.particleTexture.getMinU();
        float u1 = this.particleTexture.getMaxU();
        float v0 = this.particleTexture.getMinV();
        float v1 = this.particleTexture.getMaxV();
        int light = this.getBrightnessForRender(partialTicks);
        Vector3f corner = new Vector3f();
        for (int plane = 0; plane < 4; plane++) {
            Quaternionf turn = new Quaternionf().rotationY(this.yaw)
                .rotateX(this.pitch)
                .rotateY((float) (this.roll + Math.PI / 2 * plane));
            for (int i = 0; i < 4; i++) {
                corner.set(i < 2 ? -1 : 1, i == 1 || i == 2 ? 2 : 0, 0).rotate(turn).mul(SIZE).add(x, y, z);
                buffer.pos(corner.x, corner.y, corner.z)
                    .tex(i < 2 ? u1 : u0, i == 1 || i == 2 ? v0 : v1)
                    .color(1.0F, 1.0F, 1.0F, 1.0F)
                    .lightmap(light >> 16 & 0xFFFF, light & 0xFFFF)
                    .endVertex();
            }
        }
    }

    @Override
    public int getFXLayer() {
        return 1;
    }
}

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
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.bell.SoulPulseEffect;

/** A soul rising over a dark spot, or the glow lying under it. Light puts both out. */
@SideOnly(Side.CLIENT)
final class SoulParticle extends Particle {

    enum Kind {
        SOUL, BASE
    }

    private static final int START_FRAMES = 17;

    private static final int LOOP_FRAMES = 16;

    private static final int END_FRAMES = 20;

    private static final int BASE_FRAMES = 8;

    private static final int TICKS_PER_FRAME = 2;

    private final Kind kind;

    private final int loops;

    SoulParticle(World world, double x, double y, double z, Kind kind) {
        super(world, x, y, z);
        this.kind = kind;
        this.loops = 1 + this.rand.nextInt(2);
        this.particleMaxAge = kind == Kind.BASE ? 90 + this.rand.nextInt(50)
            : TICKS_PER_FRAME * (START_FRAMES + this.loops * LOOP_FRAMES + END_FRAMES);
        this.frame();
    }

    static String[] sprites() {
        String[] names = new String[START_FRAMES + LOOP_FRAMES + END_FRAMES + BASE_FRAMES];
        for (int index = 0; index < names.length; index++) {
            names[index] = name(index);
        }
        return names;
    }

    private static String name(int index) {
        if (index < START_FRAMES) {
            return "soul_sprite_start_" + (index + 1);
        }
        if (index < START_FRAMES + LOOP_FRAMES) {
            return "soul_sprite_anim_" + (index - START_FRAMES + 1);
        }
        if (index < START_FRAMES + LOOP_FRAMES + END_FRAMES) {
            return "soul_sprite_end_" + (index - START_FRAMES - LOOP_FRAMES + 1);
        }
        return "soul_base_" + (index - START_FRAMES - LOOP_FRAMES - END_FRAMES);
    }

    private void frame() {
        int index;
        int step = this.particleAge / TICKS_PER_FRAME;
        if (this.kind == Kind.BASE) {
            index = START_FRAMES + LOOP_FRAMES + END_FRAMES + this.particleAge % BASE_FRAMES;
        } else if (step < START_FRAMES) {
            index = step;
        } else if (step < START_FRAMES + this.loops * LOOP_FRAMES) {
            index = START_FRAMES + (step - START_FRAMES) % LOOP_FRAMES;
        } else {
            index = Math.min(START_FRAMES + LOOP_FRAMES + END_FRAMES - 1,
                step - (this.loops - 1) * LOOP_FRAMES);
        }
        this.setParticleTexture(Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(new ResourceLocation("create", "particle/" + name(index)).toString()));
    }

    @Override
    public void onUpdate() {
        if (++this.particleAge >= this.particleMaxAge
            || !SoulPulseEffect.isDark(this.world, new BlockPos(this.posX, this.posY, this.posZ))) {
            this.setExpired();
            return;
        }
        this.frame();
    }

    /** The soul turns to face the camera about its upright. The glow lies flat. */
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
        if (this.kind == Kind.BASE) {
            corner(buffer, x - 0.5F, y, z - 0.5F, u0, v0);
            corner(buffer, x - 0.5F, y, z + 0.5F, u0, v1);
            corner(buffer, x + 0.5F, y, z + 0.5F, u1, v1);
            corner(buffer, x + 0.5F, y, z - 0.5F, u1, v0);
            return;
        }
        float sideX = rotationX * 0.5F;
        float sideZ = rotationYZ * 0.5F;
        corner(buffer, x - sideX, y, z - sideZ, u1, v1);
        corner(buffer, x - sideX, y + 1, z - sideZ, u1, v0);
        corner(buffer, x + sideX, y + 1, z + sideZ, u0, v0);
        corner(buffer, x + sideX, y, z + sideZ, u0, v1);
    }

    private static void corner(BufferBuilder buffer, float x, float y, float z, float u, float v) {
        buffer.pos(x, y, z).tex(u, v).color(1.0F, 1.0F, 1.0F, 1.0F).lightmap(240, 240).endVertex();
    }

    @Override
    public int getFXLayer() {
        return 1;
    }
}

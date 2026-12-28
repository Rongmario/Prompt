/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.kinetics.fan.AirCurrent;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;
import zone.rong.prompt.foundation.utility.ColorHelper;

/** A wisp that rides a fan's air, taking the colour of whatever the air passes through. */
@SideOnly(Side.CLIENT)
public final class AirFlowParticle extends Particle {

    private final EncasedFanBlockEntity fan;

    private AirFlowParticle(World world, EncasedFanBlockEntity fan, Vec3d at) {
        super(world, at.x, at.y, at.z);
        this.fan = fan;
        this.setPosition(at.x + this.spread(), at.y + this.spread(), at.z + this.spread());
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.particleScale *= 0.75F;
        this.particleMaxAge = 40;
        this.canCollide = false;
        this.tint(0xEEEEEE, 0.25F);
        this.frame(7);
    }

    public static void spawn(World world, EncasedFanBlockEntity fan, Vec3d at) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new AirFlowParticle(world, fan, at));
    }

    private double spread() {
        return (this.rand.nextDouble() - 0.5D) * 0.5D;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        AirCurrent current = this.fan.airCurrent;
        EnumFacing direction = current.getDirection();
        if (this.fan.isInvalid() || this.particleAge++ >= this.particleMaxAge || direction == null
            || !current.getBounds().grow(0.25D).contains(new Vec3d(this.posX, this.posY, this.posZ))) {
            this.setExpired();
            return;
        }

        BlockPos source = this.fan.getPos();
        float reach = current.getMaxDistance();
        double distance = Math.abs((this.posX - source.getX() - 0.5D) * direction.getXOffset()
            + (this.posY - source.getY() - 0.5D) * direction.getYOffset()
            + (this.posZ - source.getZ() - 0.5D) * direction.getZOffset()) - 0.5D;
        if (distance > reach + 1 || distance < -0.25D) {
            this.setExpired();
            return;
        }
        double speed = (current.isPushing() ? 1 : -1) / 16.0D * (reach - (distance - 1));
        this.motionX = direction.getXOffset() * speed;
        this.motionY = direction.getYOffset() * speed;
        this.motionZ = direction.getZOffset() * speed;

        FanProcessingType type = current.typeAt((float) distance);
        if (type == null) {
            this.tint(0xEEEEEE, 0.25F);
            this.frame(MathHelper.clamp((int) (distance / reach * 8) + this.rand.nextInt(4), 0, 7));
        } else {
            this.morph(type);
            this.frame(this.rand.nextInt(3));
        }
        this.move(this.motionX, this.motionY, this.motionZ);
    }

    private void morph(FanProcessingType type) {
        switch (type) {
            case BLASTING -> {
                this.tint(ColorHelper.mix(0xFF4400, 0xFF8855, this.rand.nextFloat()), 0.5F);
                this.puff(EnumParticleTypes.FLAME, 32, 0.25D);
                this.puff(EnumParticleTypes.BLOCK_CRACK, 16, 0.25D, Block.getStateId(Blocks.LAVA.getDefaultState()));
            }
            case HAUNTING -> {
                this.tint(ColorHelper.mix(0x000000, 0x126568, this.rand.nextFloat()), 1.0F);
                this.puff(EnumParticleTypes.FLAME, 128, 0.125D);
                this.puff(EnumParticleTypes.SMOKE_NORMAL, 32, 0.125D);
            }
            case SMOKING -> {
                this.tint(ColorHelper.mix(0x000000, 0x555555, this.rand.nextFloat()), 1.0F);
                this.puff(EnumParticleTypes.SMOKE_NORMAL, 32, 0.125D);
                this.puff(EnumParticleTypes.SMOKE_LARGE, 32, 0.125D);
            }
            case SPLASHING -> {
                this.tint(ColorHelper.mix(0x4499FF, 0x2277FF, this.rand.nextFloat()), 1.0F);
                // A bubble dies at once out of water here, so both of Create's puffs are splashes.
                this.puff(EnumParticleTypes.WATER_SPLASH, 16, 0.125D);
            }
        }
    }

    private void puff(EnumParticleTypes type, int oneIn, double share, int... arguments) {
        if (this.rand.nextInt(oneIn) == 0) {
            this.world.spawnParticle(type, this.posX, this.posY, this.posZ,
                this.motionX * share, this.motionY * share, this.motionZ * share, arguments);
        }
    }

    private void tint(int rgb, float alpha) {
        this.setRBGColorF((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        this.setAlphaF(alpha);
    }

    /** One of the eight smoke puffs on the game's particle sheet, the largest at zero. */
    private void frame(int index) {
        this.setParticleTextureIndex(7 - index * 7 / 8);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.utility.VecHelper;

/** A faint puff of air that twirls from where it starts to where it is bound. */
@SideOnly(Side.CLIENT)
public final class AirParticle extends Particle {

    private final Vec3d origin;
    private final Vec3d travel;
    private final float drag;
    private final float twirlRadius;
    private final float twirlOffset;
    private final EnumFacing.Axis twirlAxis;

    private AirParticle(World world, Vec3d origin, Vec3d travel, float drag, float speed) {
        super(world, origin.x, origin.y, origin.z);
        this.origin = origin;
        this.travel = travel;
        this.drag = drag;
        this.twirlRadius = this.rand.nextFloat() / 6;
        this.twirlOffset = this.rand.nextFloat() * 360;
        this.twirlAxis = this.rand.nextBoolean() ? EnumFacing.Axis.X : EnumFacing.Axis.Z;
        this.particleMaxAge = Math.max(1, Math.min((int) (travel.length() / speed), 60));
        this.particleScale *= 0.75F;
        this.particleAlpha = 0.25F;
        this.canCollide = false;
        this.setParticleTextureIndex(7);
    }

    /**
     * @param travel how far the puff goes and which way
     * @param drag above 1 it starts slowly, below 1 it slows as it arrives
     * @param speed blocks a tick, which sets how long it lasts
     */
    public static void spawn(World world, Vec3d at, Vec3d travel, float drag, float speed) {
        if (travel.lengthSquared() != 0) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new AirParticle(world, at, travel, drag, speed));
        }
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        float progress = (float) Math.pow((float) this.particleAge / this.particleMaxAge, this.drag);
        Vec3d twirl = VecHelper.rotate(new Vec3d(0, this.twirlRadius, 0),
            (progress * 720 + this.twirlOffset) % 360, this.twirlAxis);
        Vec3d at = this.origin.add(this.travel.scale(progress)).add(twirl);
        this.setPosition(at.x, at.y, at.z);
        this.setParticleTextureIndex(7 - this.particleAge * 7 / this.particleMaxAge);
    }
}

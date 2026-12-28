/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleSimpleAnimated;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.ColorHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** A spark that circles a component's axis the way it turns, seen through goggles. */
@SideOnly(Side.CLIENT)
public final class RotationIndicatorParticle extends ParticleSimpleAnimated {

    private final Vec3d origin;
    private final EnumFacing.Axis axis;
    private final float outerRadius;
    private final float speed;
    private float radius;

    private RotationIndicatorParticle(World world, Vec3d origin, EnumFacing.Axis axis, int color, float speed,
                                      float innerRadius, float outerRadius) {
        super(world, origin.x, origin.y, origin.z, 160, 8, 0);
        this.origin = origin;
        this.axis = axis;
        this.speed = speed;
        this.radius = innerRadius;
        this.outerRadius = outerRadius;
        this.particleScale *= 0.75F;
        this.particleMaxAge = 10 + this.rand.nextInt(32);
        this.setColor(ColorHelper.mix(color, 0xFFFFFF, 0.5F));
        this.setColorFade(color);
        this.move(0, 0, 0);
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
    }

    public static void spawnRing(BlockPos pos) {
        Minecraft client = Minecraft.getMinecraft();
        if (!GogglesItem.isWearingGoggles(client.player)
            || !(client.world.getTileEntity(pos) instanceof KineticBlockEntity kinetic) || kinetic.getSpeed() == 0) {
            return;
        }
        IBlockState state = client.world.getBlockState(pos);
        if (!(state.getBlock() instanceof KineticBlock block)) {
            return;
        }
        SpeedLevel level = SpeedLevel.of(kinetic.getSpeed());
        for (int i = 0; i < 20; i++) {
            client.effectRenderer.addEffect(new RotationIndicatorParticle(client.world,
                VecHelper.getCenterOf(pos), block.getRotationAxis(state), level.getColor(),
                level.getParticleSpeed() * Math.signum(kinetic.getSpeed()),
                block.getParticleInitialRadius(state), block.getParticleTargetRadius(state)));
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.radius += (this.outerRadius - this.radius) * 0.1F;
    }

    /** Placed on the circle outright, later sparks of a ring trailing further behind. */
    @Override
    public void move(double x, double y, double z) {
        float angle = AnimationTickHolder.getTicks() * this.speed % 360
            - this.speed / 2 * this.particleAge * ((float) this.particleAge / this.particleMaxAge);
        if (this.speed < 0 && this.axis == EnumFacing.Axis.Y) {
            angle += 180;
        }
        Vec3d arm = this.axis == EnumFacing.Axis.Y ? new Vec3d(this.radius, 0, 0) : new Vec3d(0, this.radius, 0);
        Vec3d at = VecHelper.rotate(arm, angle, this.axis).add(this.origin);
        this.setPosition(at.x, at.y, at.z);
    }
}

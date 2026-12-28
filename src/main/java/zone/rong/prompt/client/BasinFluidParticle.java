/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;

/** A blot lying on the fluid in a basin, which a mixer flings from the middle to the rim. */
@SideOnly(Side.CLIENT)
public final class BasinFluidParticle extends FluidParticle {

    private final BlockPos basin;
    private final float lift;
    private final Vec3d middle;
    private final Vec3d target;
    private float size;

    private BasinFluidParticle(World world, FluidStack fluid, Vec3d at, boolean flung) {
        super(world, fluid, at, Vec3d.ZERO);
        this.basin = new BlockPos(at);
        this.middle = new Vec3d(this.basin.getX() + 0.5D, at.y, this.basin.getZ() + 0.5D);
        Vec3d out = new Vec3d(at.x - this.middle.x, 0, at.z - this.middle.z);
        this.target = flung ? this.middle.add(out.normalize().scale(0.375D)) : null;
        this.particleGravity = 0;
        this.canCollide = false;
        this.particleMaxAge = flung ? 20 : 60;
        this.lift = this.rand.nextFloat() / 32;
        this.setPosition(flung ? this.middle.x : at.x, at.y + this.lift, flung ? this.middle.z : at.z);
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
    }

    public static void spawn(World world, FluidStack fluid, Vec3d at, boolean flung) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new BasinFluidParticle(world, fluid, at, flung));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float age = (float) this.particleAge / this.particleMaxAge;
        this.size = this.target != null ? Math.max(1 / 32.0F, age / 8)
            : (1 - Math.abs(this.particleAge - this.particleMaxAge / 2.0F) / this.particleMaxAge) / 8;

        double y = this.posY;
        if (this.particleAge % 2 == 0) {
            if (!(this.world.getTileEntity(this.basin) instanceof BasinBlockEntity contents)) {
                this.setExpired();
                return;
            }
            float units = contents.getTotalFluidUnits(0);
            y = this.basin.getY() + 2 / 16.0F + 12 / 16.0F * MathHelper.clamp(units < 1 ? 0 : units / 2000, 0, 1)
                + this.lift;
        }
        if (this.target == null) {
            this.setPosition(this.posX, y, this.posZ);
        } else {
            this.setPosition(this.middle.x + (this.target.x - this.middle.x) * age, y,
                this.middle.z + (this.target.z - this.middle.z) * age);
        }
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity viewer, float partialTick, float rotationX,
                               float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        float x = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTick - interpPosX);
        float y = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTick - interpPosY);
        float z = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTick - interpPosZ);
        this.quad(buffer, partialTick,
            x - this.size, y, z - this.size,
            x - this.size, y, z + this.size,
            x + this.size, y, z + this.size,
            x + this.size, y, z - this.size);
    }
}

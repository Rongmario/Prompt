/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.fluids.FluidPropagator;
import zone.rong.prompt.content.fluids.PipeConnection;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import zone.rong.prompt.foundation.utility.VecHelper;

/** A drop of a fluid, cut from its still texture. The ways fluids spray about start here. */
@SideOnly(Side.CLIENT)
public class FluidParticle extends Particle {

    private static final float RIM_RADIUS = 1 / 4.0F + 1 / 64.0F;

    private final FluidStack fluid;
    private final float cornerU;
    private final float cornerV;

    FluidParticle(World world, FluidStack fluid, Vec3d at, Vec3d motion) {
        super(world, at.x, at.y, at.z);
        this.fluid = fluid;
        this.setParticleTexture(Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite(fluid.getFluid().getStill(fluid).toString()));
        this.particleGravity = 1;
        int color = fluid.getFluid().getColor(fluid);
        this.particleRed = 0.8F * (color >> 16 & 0xFF) / 255.0F;
        this.particleGreen = 0.8F * (color >> 8 & 0xFF) / 255.0F;
        this.particleBlue = 0.8F * (color & 0xFF) / 255.0F;
        this.motionX = motion.x;
        this.motionY = motion.y;
        this.motionZ = motion.z;
        this.particleScale /= 2;
        this.cornerU = this.rand.nextFloat() * 3;
        this.cornerV = this.rand.nextFloat() * 3;
    }

    public static void spawn(World world, FluidStack fluid, Vec3d at, Vec3d motion) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new FluidParticle(world, fluid, at, motion));
    }

    /** The burst a spout makes filling what stands two blocks under it. */
    public static void spoutSplash(World world, BlockPos spout, FluidStack fluid) {
        Vec3d at = VecHelper.getCenterOf(spout).subtract(0, 2 - 5 / 16.0D, 0);
        for (int i = 0; i < 20; i++) {
            Vec3d motion = VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, 0.125F);
            spawn(world, fluid, at, new Vec3d(motion.x, Math.abs(motion.y), motion.z));
        }
    }

    /** The burst a hose pulley makes where it takes or leaves a fluid block. */
    public static void splash(BlockPos pos, String fluidName) {
        World world = Minecraft.getMinecraft().world;
        Block block = FluidRegistry.isFluidRegistered(fluidName) ? FluidRegistry.getFluid(fluidName).getBlock() : null;
        if (block == null) {
            return;
        }
        Vec3d center = VecHelper.getCenterOf(pos);
        for (int i = 0; i < 20; i++) {
            Vec3d offset = VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, 0.25F);
            Vec3d at = center.add(offset);
            world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, at.x, at.y, at.z, offset.x, offset.y, offset.z,
                Block.getStateId(block.getDefaultState()));
        }
    }

    /**
     * Liquid pours from an open end of a pipe while it flows. A closed joint drips now and then,
     * and once when the liquid first reaches it.
     */
    public static void atPipe(World world, BlockPos pos, EnumFacing side, PipeConnection.Flow flow,
                              boolean arrived) {
        Entity viewer = Minecraft.getMinecraft().getRenderViewEntity();
        if (viewer == null || viewer.getDistanceSqToCenter(pos) > 20 * 20) {
            return;
        }
        boolean open = FluidPropagator.isOpenEnd(world, pos, side);
        int drops = (open || world.rand.nextInt(1000) == 0 ? 1 : 0) + (arrived ? 1 : 0);
        Vec3d direction = new Vec3d(side.getDirectionVec());
        Vec3d center = VecHelper.getCenterOf(pos);
        for (int i = 0; i < drops; i++) {
            if (open) {
                Vec3d offset = VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, RIM_RADIUS * 0.75F);
                double along = 0.5D + world.rand.nextFloat() / 4;
                Vec3d from = inPlane(offset, side).add(direction.scale(along));
                Vec3d motion = from.scale(0.25D);
                Vec3d at = center.add(from);
                if (flow.inbound) {
                    at = at.add(motion);
                    motion = center.add(direction.scale(0.5D)).subtract(at).scale(1 / 16.0D);
                }
                spawn(world, flow.fluid, at.subtract(0, 1 / 16.0D, 0), motion);
            } else {
                Vec3d offset = VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, 1).normalize();
                Vec3d rim = inPlane(new Vec3d(MathHelper.clamp(offset.x, -RIM_RADIUS, RIM_RADIUS),
                    MathHelper.clamp(offset.y, -RIM_RADIUS, RIM_RADIUS),
                    MathHelper.clamp(offset.z, -RIM_RADIUS, RIM_RADIUS)), side)
                    .add(direction.scale(0.45D + world.rand.nextFloat() / 16));
                drip(world, flow.fluid, center.add(rim).subtract(0, 1 / 16.0D, 0), rim.scale(0.05D));
            }
        }
    }

    private static void drip(World world, FluidStack fluid, Vec3d at, Vec3d motion) {
        EnumParticleTypes vanilla = fluid.getFluid() == FluidRegistry.WATER ? EnumParticleTypes.DRIP_WATER
            : fluid.getFluid() == FluidRegistry.LAVA ? EnumParticleTypes.DRIP_LAVA : null;
        if (vanilla == null) {
            spawn(world, fluid, at, motion);
        } else {
            world.spawnParticle(vanilla, at.x, at.y, at.z, motion.x, motion.y, motion.z);
        }
    }

    private static Vec3d inPlane(Vec3d vec, EnumFacing normal) {
        return new Vec3d(normal.getAxis() == EnumFacing.Axis.X ? 0 : vec.x,
            normal.getAxis() == EnumFacing.Axis.Y ? 0 : vec.y,
            normal.getAxis() == EnumFacing.Axis.Z ? 0 : vec.z);
    }

    /** A potion's drops give off its colour as they land. */
    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!(this.fluid.getFluid() instanceof PotionFluid)) {
            return;
        }
        if (this.onGround) {
            this.setExpired();
        }
        if (!this.isAlive() && (this.onGround || this.rand.nextInt(8) != 0)) {
            int color = this.fluid.getFluid().getColor(this.fluid);
            this.world.spawnParticle(EnumParticleTypes.SPELL_MOB, this.posX, this.posY, this.posZ,
                (color >> 16 & 0xFF) / 255.0D, (color >> 8 & 0xFF) / 255.0D, (color & 0xFF) / 255.0D);
        }
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        int light = super.getBrightnessForRender(partialTick);
        int block = Math.max(light >> 4 & 0xF, this.fluid.getFluid().getLuminosity(this.fluid));
        return light & 0xFFFF0000 | block << 4;
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    /** Half the width of the drop, in blocks. */
    float size() {
        return 0.1F * this.particleScale;
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity viewer, float partialTick, float rotationX,
                               float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        float size = this.size();
        float x = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTick - interpPosX);
        float y = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTick - interpPosY);
        float z = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTick - interpPosZ);
        this.quad(buffer, partialTick,
            x - (rotationX + rotationXY) * size, y - rotationZ * size, z - (rotationYZ + rotationXZ) * size,
            x - (rotationX - rotationXY) * size, y + rotationZ * size, z - (rotationYZ - rotationXZ) * size,
            x + (rotationX + rotationXY) * size, y + rotationZ * size, z + (rotationYZ + rotationXZ) * size,
            x + (rotationX - rotationXY) * size, y - rotationZ * size, z + (rotationYZ - rotationXZ) * size);
    }

    /** A quad carrying this drop's quarter of the texture, its corners counter clockwise. */
    void quad(BufferBuilder buffer, float partialTick, float... corners) {
        float u0 = this.particleTexture.getInterpolatedU(this.cornerU * 4);
        float u1 = this.particleTexture.getInterpolatedU((this.cornerU + 1) * 4);
        float v0 = this.particleTexture.getInterpolatedV(this.cornerV * 4);
        float v1 = this.particleTexture.getInterpolatedV((this.cornerV + 1) * 4);
        int light = this.getBrightnessForRender(partialTick);
        for (int i = 0; i < 4; i++) {
            buffer.pos(corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2])
                .tex(i < 2 ? u0 : u1, i == 1 || i == 2 ? v0 : v1)
                .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
                .lightmap(light >> 16 & 0xFFFF, light & 0xFFFF)
                .endVertex();
        }
    }
}

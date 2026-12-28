/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Sparks off a carriage's wheels as it runs and brakes, and a hiss of steam as it comes to rest. */
@SideOnly(Side.CLIENT)
public class CarriageParticles {

    private final CarriageContraptionEntity entity;
    private final LerpedFloat brakes = LerpedFloat.linear();

    private boolean arrived = true;
    private int depressurise;
    private float steam;
    private double previousSpeed;
    private Vec3d previousPosition;

    public CarriageParticles(CarriageContraptionEntity entity) {
        this.entity = entity;
        this.previousPosition = entity.getPositionVector();
    }

    public void tick() {
        Vec3d position = this.entity.getPositionVector();
        Vec3d motion = position.subtract(this.previousPosition);
        this.previousPosition = position;
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        Contraption contraption = this.entity.getContraption();
        if (camera == null || contraption == null || camera.getDistanceSq(this.entity) > 64 * 64) {
            return;
        }

        double speed = motion.length();
        if (this.arrived && speed > 0.01) {
            this.arrived = false;
            this.steam /= 2;
        }
        this.arrived |= this.entity.isStalled();
        this.steam = (float) Math.min(this.steam + Math.min(0.5, speed / 10), 10);
        if (speed < 0.002) {
            if (!this.arrived) {
                this.arrived = true;
                this.depressurise = (int) (20 * this.steam / 10);
            }
        } else {
            this.depressurise = 0;
        }
        if (this.depressurise > 0) {
            this.depressurise--;
        }

        this.brakes.chase(this.previousSpeed > speed + speed / 512 ? 1 : 0, 0.25, LerpedFloat.Chaser.exp(0.625));
        this.brakes.tickChaser();
        this.previousSpeed = speed;

        // The share of the chances to spray that come to nothing. A crawling train throws the most.
        float cutoff = speed < 1 / 8.0 ? 0 : 1 / 8.0F;
        if (speed > 1 / 6.0) {
            cutoff = Math.max(cutoff, this.brakes.getValue() * 1.15F);
        }
        for (StructureBlockInfo block : contraption.getBlocks().values()) {
            if (block.state().getBlock() instanceof AbstractBogeyBlock) {
                this.spray(block.pos(), block.state(), motion, cutoff);
            }
        }
    }

    private void spray(BlockPos bogey, IBlockState state, Vec3d motion, float cutoff) {
        Random random = this.entity.world.rand;
        boolean spark = this.depressurise == 0 || this.depressurise > 10;
        boolean alongX = state.getValue(AbstractBogeyBlock.AXIS) == EnumFacing.Axis.X;
        float turn = this.entity.getBogeyTurn(bogey.equals(BlockPos.ORIGIN));
        for (int side = -1; side <= 1; side += 2) {
            if (random.nextFloat() > cutoff && (spark || random.nextInt(4) == 0)) {
                continue;
            }
            for (int axle = -1; axle <= 1; axle += 2) {
                if (random.nextFloat() > cutoff && (spark || random.nextInt(4) == 0)) {
                    continue;
                }
                double across = side * 1.15;
                Vec3d offset = VecHelper.rotate(alongX ? new Vec3d(axle, 0, across) : new Vec3d(across, 0, axle),
                    turn, EnumFacing.Axis.Y);
                double out = side * (spark ? 0.5 : 0.25);
                Vec3d fling = VecHelper.rotate(alongX ? new Vec3d(0, 0, out) : new Vec3d(out, 0, 0),
                    turn, EnumFacing.Axis.Y).add(0, spark ? 0.49 : -0.29, 0);
                Vec3d at = this.entity.toGlobalVector(new Vec3d(bogey.getX() + 0.5 + offset.x,
                    bogey.getY() + (spark ? -0.6 : 0.32), bogey.getZ() + 0.5 + offset.z), 1);
                Vec3d velocity = this.entity.applyRotation(fling, 1).add(motion.scale(0.75));
                this.entity.world.spawnParticle(spark ? EnumParticleTypes.CRIT : EnumParticleTypes.EXPLOSION_NORMAL,
                    at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
            }
        }
    }
}

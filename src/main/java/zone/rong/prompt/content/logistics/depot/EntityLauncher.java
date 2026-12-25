/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The arc an ejector throws along. Minecraft's drag per tick is 0.91 horizontally and 0.98
 * vertically, so the launch velocity that lands a given distance away is solved from those two
 * series rather than simulated.
 */
public class EntityLauncher {

    private int horizontalDistance;

    private int verticalDistance;

    private double yMotion;

    private double xMotion;

    private double totalFlyingTicks;

    public EntityLauncher(int horizontalDistance, int verticalDistance) {
        this.set(horizontalDistance, verticalDistance);
    }

    public void set(int horizontalDistance, int verticalDistance) {
        this.horizontalDistance = horizontalDistance;
        this.verticalDistance = verticalDistance;
        this.recalculateTrajectory();
    }

    public void clamp(int max) {
        this.set(Math.min(this.horizontalDistance, max),
            Integer.signum(this.verticalDistance) * Math.min(Math.abs(this.verticalDistance), max));
    }

    public int getHorizontalDistance() {
        return this.horizontalDistance;
    }

    public int getVerticalDistance() {
        return this.verticalDistance;
    }

    public double getTotalFlyingTicks() {
        return this.totalFlyingTicks;
    }

    public void applyMotion(Entity entity, EnumFacing facing) {
        Vec3d motion = VecHelper.rotate(new Vec3d(0, this.yMotion, this.xMotion),
            AngleHelper.horizontalAngle(facing), EnumFacing.Axis.Y);
        entity.motionX = motion.x * 0.91;
        entity.motionY = motion.y * 0.98;
        entity.motionZ = motion.z * 0.91;
        entity.velocityChanged = true;
    }

    public Vec3d getGlobalPos(double t, EnumFacing facing, BlockPos launcher) {
        Vec3d start = new Vec3d(launcher.getX() + 0.5, launcher.getY() + 0.5, launcher.getZ() + 0.5);
        float xt = this.x(t);
        float yt = this.y(t);

        // The arc is nudged onto the target over its last third, since the series only approximates.
        double progress = MathHelper.clamp(t / this.getTotalFlyingTicks(), 0, 1);
        double correction = Math.pow(progress, 3);
        Vec3d vec = new Vec3d(0,
            yt + (this.verticalDistance - yt) * correction * 0.5,
            xt + (this.horizontalDistance - xt) * correction);
        return VecHelper.rotate(vec, 180 + AngleHelper.horizontalAngle(facing),
            EnumFacing.Axis.Y).add(start);
    }

    public Vec3d getGlobalVelocity(double t, EnumFacing facing, BlockPos launcher) {
        return VecHelper.rotate(new Vec3d(0, this.dy(t), this.dx(t)),
            180 + AngleHelper.horizontalAngle(facing), EnumFacing.Axis.Y);
    }

    private float x(double t) {
        return (float) (this.xMotion * -10.6033 * (-1 + Math.pow(0.91, t)));
    }

    private float y(double t) {
        double f = Math.pow(0.98, t);
        return (float) (this.yMotion * -49.4983 * f + 49.4983 * this.yMotion
            - 194.033 * f - 3.92 * t + 194.033);
    }

    private float dx(double t) {
        return (float) (this.xMotion * Math.pow(0.91, t));
    }

    private float dy(double t) {
        double f = Math.pow(0.98, t);
        return (float) (this.yMotion * f + (f - 1) / (0.98 - 1) * -0.0784);
    }

    private void recalculateTrajectory() {
        double xTarget = this.horizontalDistance;
        double yTarget = this.verticalDistance;

        double xError = -0.0007 * Math.pow(xTarget + 0.5, 2) + 0.484
            - Math.min(5, yTarget) / 5
                * Math.min(1, 0.076 * xTarget - 0.0014 * xTarget * xTarget);
        double yPeak = Math.max(0, yTarget + (xTarget + 0.5) / 8.0) + (xTarget <= 1 ? 1 : 4);
        this.yMotion = Math.sqrt(2 * yPeak / 13) + 0.015 * yPeak;
        double tPeak = Math.log(98 / (25 * this.yMotion + 98))
            / (2 * Math.log(7) - 2 * Math.log(5) - Math.log(2));
        this.totalFlyingTicks =
            Math.sqrt(yPeak - this.yMotion) * 4.87 + 0.115 * (yPeak - this.yMotion) + tPeak;
        this.xMotion = (xTarget - xError + 0.5)
            / (-10.6033 * (-1 + Math.pow(0.91, this.totalFlyingTicks)));
    }
}

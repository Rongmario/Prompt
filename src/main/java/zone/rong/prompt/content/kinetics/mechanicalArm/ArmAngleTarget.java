/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Where the arm's joints have to sit for its claw to reach a point. Two segments of fixed length,
 * so the angles come out of the law of cosines.
 */
public class ArmAngleTarget {

    static final ArmAngleTarget NO_TARGET = new ArmAngleTarget();

    /** Lower arm length, in blocks. */
    private static final float LOWER_LENGTH = 14 / 16.0F;

    /** Upper arm length, in blocks. */
    private static final float UPPER_LENGTH = 15 / 16.0F;

    float baseAngle;
    float lowerArmAngle;
    float upperArmAngle;
    float headAngle;

    private ArmAngleTarget() {
        this.lowerArmAngle = 135;
        this.upperArmAngle = 45;
        this.headAngle = 0;
    }

    public ArmAngleTarget(BlockPos armPos, Vec3d pointTarget, EnumFacing clawFacing,
                          boolean ceiling) {
        Vec3d origin = VecHelper.getCenterOf(armPos).add(0, ceiling ? -6 / 16.0D : 6 / 16.0D, 0);
        Vec3d clawTarget = pointTarget;
        Vec3d target = pointTarget
            .add(new Vec3d(clawFacing.getOpposite().getDirectionVec()).scale(0.5D));

        Vec3d diff = target.subtract(origin);
        float horizontalDistance = (float) new Vec3d(diff.x, 0, diff.z).length();

        float baseAngle = (float) Math.toDegrees(MathHelper.atan2(diff.x, diff.z)) + 180;
        if (ceiling) {
            diff = new Vec3d(diff.x, -diff.y, diff.z);
            baseAngle = 180 - baseAngle;
        }

        float alphaOffset = (float) Math.toDegrees(MathHelper.atan2(diff.y, horizontalDistance));

        float lowerSquared = LOWER_LENGTH * LOWER_LENGTH;
        float upperSquared = UPPER_LENGTH * UPPER_LENGTH;
        float diffLength = MathHelper.clamp(
            MathHelper.sqrt(diff.y * diff.y + horizontalDistance * horizontalDistance),
            1 / 8.0F, LOWER_LENGTH + UPPER_LENGTH);
        float diffSquared = diffLength * diffLength;

        float alphaRatio = (-upperSquared + lowerSquared + diffSquared)
            / (2 * LOWER_LENGTH * diffLength);
        float alpha = (float) Math.toDegrees(Math.acos(alphaRatio)) + alphaOffset;
        float betaRatio = (-diffSquared + lowerSquared + upperSquared)
            / (2 * UPPER_LENGTH * LOWER_LENGTH);
        float beta = (float) Math.toDegrees(Math.acos(betaRatio));

        if (Float.isNaN(alpha)) {
            alpha = 0;
        }
        if (Float.isNaN(beta)) {
            beta = 0;
        }

        Vec3d headPos = Vec3d.ZERO;
        headPos = VecHelper.rotate(headPos.add(0, UPPER_LENGTH, 0), beta + 180,
            EnumFacing.Axis.X);
        headPos = VecHelper.rotate(headPos.add(0, LOWER_LENGTH, 0), alpha - 90,
            EnumFacing.Axis.X);
        headPos = VecHelper.rotate(headPos, baseAngle, EnumFacing.Axis.Y);
        headPos = VecHelper.rotate(headPos, ceiling ? 180 : 0, EnumFacing.Axis.X);
        headPos = headPos.add(origin);

        Vec3d headDiff = clawTarget.subtract(headPos);
        if (ceiling) {
            headDiff = new Vec3d(headDiff.x, -headDiff.y, headDiff.z);
        }
        float horizontalHeadDistance = (float) new Vec3d(headDiff.x, 0, headDiff.z)
            .length();
        float headAngle = (float) (alpha + beta + 135
            - Math.toDegrees(MathHelper.atan2(headDiff.y, horizontalHeadDistance)));

        this.lowerArmAngle = alpha;
        this.upperArmAngle = beta;
        this.headAngle = -headAngle;
        this.baseAngle = baseAngle;
    }
}

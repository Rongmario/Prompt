/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;

import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Two boxes side by side on top of the roller's casing. */
class RollerValueBox extends ValueBoxTransform {

    private final Vec3d southOffset;

    RollerValueBox(int sideways) {
        this.southOffset = new Vec3d((8 + sideways) / 16.0, 15.5 / 16, 11 / 16.0);
    }

    @Override
    public @Nullable Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
        return side != EnumFacing.UP ? null
            : VecHelper.rotateCentered(this.southOffset, angle(state), EnumFacing.Axis.Y);
    }

    @Override
    public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
        rotateY(matrix, angle(state));
        rotateX(matrix, 90);
    }

    /** Tighter than usual, so the two boxes do not catch each other's clicks. */
    @Override
    public boolean testHit(IBlockState state, EnumFacing side, Vec3d localHit) {
        Vec3d offset = this.getLocalOffset(state, side);
        return offset != null && localHit.distanceTo(offset) < this.getScale() / 3;
    }

    private static float angle(IBlockState state) {
        return AngleHelper.horizontalAngle(state.getValue(AttachedActorBlock.FACING)) + 180;
    }
}

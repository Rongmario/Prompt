/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The filter box lying on the slope of the console. */
public class ContraptionControlsSlot extends ValueBoxTransform {

    @Override
    public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
        return VecHelper.rotateCentered(new Vec3d(8 / 16.0D, 14 / 16.0D, 5.5D / 16.0D),
            AngleHelper.horizontalAngle(state.getValue(ControlsBlock.FACING)), EnumFacing.Axis.Y);
    }

    @Override
    public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
        rotateY(matrix, AngleHelper.horizontalAngle(state.getValue(ControlsBlock.FACING)) + 180);
        rotateX(matrix, 67.5F);
    }

    @Override
    public float getScale() {
        return 0.508F;
    }
}

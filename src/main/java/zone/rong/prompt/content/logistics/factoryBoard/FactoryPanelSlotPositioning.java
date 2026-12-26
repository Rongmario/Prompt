/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The value box on one of a gauge's four panels. */
public class FactoryPanelSlotPositioning extends ValueBoxTransform {

    private final PanelSlot slot;

    public FactoryPanelSlotPositioning(PanelSlot slot) {
        this.slot = slot;
    }

    private static EnumFacing front(IBlockState state) {
        return state.getValue(FactoryPanelBlock.FACING).getOpposite();
    }

    @Override
    public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
        return this.slot.centre(front(state), 2 / 16.0);
    }

    @Override
    public boolean isSideActive(IBlockState state, EnumFacing side) {
        return state.getBlock() instanceof FactoryPanelBlock && side == front(state);
    }

    @Override
    public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
        rotateY(matrix, AngleHelper.horizontalAngle(side) + 180);
        rotateX(matrix, side == EnumFacing.UP ? 90 : side == EnumFacing.DOWN ? 270 : 0);
    }

    @Override
    public float getScale() {
        return 0.4F;
    }
}

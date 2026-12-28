/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;

/**
 * A small encased cogwheel also has a toothed slot in each side, which runs on into the next one of
 * its kind or into a large cogwheel beside it. A large one only has its casing.
 */
@SideOnly(Side.CLIENT)
public class EncasedCogCTBehaviour extends EncasedCTBehaviour {

    private final boolean large;
    private final @Nullable CTShift sideVertical;
    private final @Nullable CTShift sideHorizontal;

    public EncasedCogCTBehaviour(CTShift casing) {
        super(casing);
        this.large = true;
        this.sideVertical = null;
        this.sideHorizontal = null;
    }

    public EncasedCogCTBehaviour(CTShift casing, CTShift sideVertical, CTShift sideHorizontal) {
        super(casing);
        this.large = false;
        this.sideVertical = sideVertical;
        this.sideHorizontal = sideHorizontal;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(RotatedPillarKineticBlock.AXIS);
        if (this.large || axis == face.getAxis()) {
            boolean shaft = axis == face.getAxis()
                && state.getValue(face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                    ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT);
            return shaft ? null : super.getShift(state, face);
        }
        return axis == EnumFacing.Axis.X || axis == EnumFacing.Axis.Z && face.getAxis() == EnumFacing.Axis.X
            ? this.sideVertical : this.sideHorizontal;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(RotatedPillarKineticBlock.AXIS);
        if (this.large || axis == face.getAxis()) {
            return super.connectsTo(state, other, world, pos, otherPos, face);
        }
        if (other.getBlock() == state.getBlock()
            && other.getValue(RotatedPillarKineticBlock.AXIS) == axis) {
            return true;
        }
        BlockPos beyond = otherPos.offset(face);
        IBlockState cog = world.getBlockState(beyond);
        return ICogWheel.isLargeCog(cog) && ((IRotate) cog.getBlock()).getRotationAxis(cog) == axis;
    }

    @Override
    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        return state.getValue(RotatedPillarKineticBlock.AXIS).isHorizontal() && face.getAxis().isHorizontal()
            && face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
    }

    @Override
    protected boolean reverseUVsVertically(IBlockState state, EnumFacing face) {
        if (!this.large && state.getValue(RotatedPillarKineticBlock.AXIS) == EnumFacing.Axis.X
            && face.getAxis() == EnumFacing.Axis.Z) {
            return face != EnumFacing.SOUTH;
        }
        return super.reverseUVsVertically(state, face);
    }

    @Override
    protected boolean reverseUVsHorizontally(IBlockState state, EnumFacing face) {
        if (this.large) {
            return super.reverseUVsHorizontally(state, face);
        }
        EnumFacing.Axis axis = state.getValue(RotatedPillarKineticBlock.AXIS);
        return axis.isVertical() && face.getAxis().isHorizontal()
            || axis == EnumFacing.Axis.Z && face == EnumFacing.DOWN
            || super.reverseUVsHorizontally(state, face);
    }
}

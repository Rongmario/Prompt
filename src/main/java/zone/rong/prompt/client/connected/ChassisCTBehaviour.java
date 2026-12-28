/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;
import zone.rong.prompt.content.contraptions.chassis.LinearChassisBlock;

/** A column of linear chassis joins along its axis, and its ends join across. */
@SideOnly(Side.CLIENT)
public class ChassisCTBehaviour extends CTBehaviour {

    private final CTShift side;
    private final CTShift end;
    private final CTShift stickyEnd;

    public ChassisCTBehaviour(CTShift side, CTShift end, CTShift stickyEnd) {
        this.side = side;
        this.end = end;
        this.stickyEnd = stickyEnd;
    }

    @Override
    public CTShift getShift(IBlockState state, EnumFacing face) {
        PropertyBool sticky = ((LinearChassisBlock) state.getBlock()).getGlueableSide(state, face);
        if (sticky == null) {
            return this.side;
        }
        return state.getValue(sticky) ? this.stickyEnd : this.end;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        if (state.getBlock() != other.getBlock()
            || state.getValue(AbstractChassisBlock.AXIS) != other.getValue(AbstractChassisBlock.AXIS)) {
            return false;
        }
        return face.getAxis() != state.getValue(AbstractChassisBlock.AXIS)
            || !this.isBeingBlocked(state, world, pos, otherPos, face);
    }

    @Override
    protected EnumFacing up(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);
        return face.getAxis() == axis
            ? super.up(state, face) : EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
    }

    @Override
    protected EnumFacing right(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);
        if (axis == face.getAxis() || !axis.isHorizontal()) {
            return super.right(state, face);
        }
        if (face.getAxis().isHorizontal()) {
            return EnumFacing.DOWN;
        }
        return axis == EnumFacing.Axis.X ? EnumFacing.NORTH : EnumFacing.EAST;
    }

    @Override
    protected boolean reverseUVsHorizontally(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);
        return axis == EnumFacing.Axis.X && face.getAxis() == EnumFacing.Axis.Z
            || super.reverseUVsHorizontally(state, face);
    }

    @Override
    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);
        if (!axis.isHorizontal()) {
            return false;
        }
        return face.getAxis() == axis
            ? face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE : face == EnumFacing.DOWN;
    }
}

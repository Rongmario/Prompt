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
import zone.rong.prompt.content.kinetics.crafter.ConnectedInput;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;

/** Crafters that share their inputs join, casing on the front and back and belt on the sides. */
@SideOnly(Side.CLIENT)
public class CrafterCTBehaviour extends CTBehaviour {

    private final CTShift casing;
    private final CTShift side;
    private final CTShift otherSide;

    public CrafterCTBehaviour(CTShift casing, CTShift side, CTShift otherSide) {
        this.casing = casing;
        this.side = side;
        this.otherSide = otherSide;
    }

    @Override
    public CTShift getShift(IBlockState state, EnumFacing face) {
        EnumFacing facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        if (facing.getAxis() == face.getAxis()) {
            return this.casing;
        }
        return face.getAxis().isVertical() && facing.getAxis() != EnumFacing.Axis.X
            ? this.otherSide : this.side;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock()
            && state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING)
                == other.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING)
            && ConnectedInput.areConnected(world, pos, otherPos);
    }

    @Override
    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        EnumFacing facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        if (!face.getAxis().isVertical() || facing.getAxis() == face.getAxis()) {
            return false;
        }
        boolean negative = facing.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE;
        return face == EnumFacing.DOWN && facing.getAxis() == EnumFacing.Axis.Z ? !negative : negative;
    }
}

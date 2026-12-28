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
import zone.rong.prompt.content.logistics.vault.ItemVaultBlock;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;

/** The blocks of one vault draw as one tank, on a sheet sized to how wide it is. */
@SideOnly(Side.CLIENT)
public class ItemVaultCTBehaviour extends CTBehaviour {

    private final CTShift[] medium;
    private final CTShift[] large;

    /**
     * Both arrays run front, top, bottom, side.
     */
    public ItemVaultCTBehaviour(CTShift[] medium, CTShift[] large) {
        this.medium = medium;
        this.large = large;
    }

    @Override
    public CTShift getShift(IBlockState state, EnumFacing face) {
        CTShift[] sheets = state.getValue(ItemVaultBlock.LARGE) ? this.large : this.medium;
        if (face.getAxis() == state.getValue(ItemVaultBlock.HORIZONTAL_AXIS)) {
            return sheets[0];
        }
        return sheets[face == EnumFacing.UP ? 1 : face == EnumFacing.DOWN ? 2 : 3];
    }

    @Override
    protected EnumFacing up(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(ItemVaultBlock.HORIZONTAL_AXIS);
        boolean alongX = axis == EnumFacing.Axis.X;
        if (face.getAxis().isVertical() && alongX) {
            return super.up(state, face).rotateY();
        }
        if (face.getAxis() == axis || face.getAxis().isVertical()) {
            return super.up(state, face);
        }
        return EnumFacing.getFacingFromAxis(alongX
            ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE, axis);
    }

    @Override
    protected EnumFacing right(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(ItemVaultBlock.HORIZONTAL_AXIS);
        if (face.getAxis().isVertical() && axis == EnumFacing.Axis.X) {
            return super.right(state, face).rotateY();
        }
        if (face.getAxis() == axis || face.getAxis().isVertical()) {
            return super.right(state, face);
        }
        return EnumFacing.getFacingFromAxis(face.getAxisDirection(), EnumFacing.Axis.Y);
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state == other && ConnectivityHandler.isConnected(world, pos, otherPos);
    }
}

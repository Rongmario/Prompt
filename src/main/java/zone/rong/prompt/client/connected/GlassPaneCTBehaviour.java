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

/** Panes join their own kind, and read the sheet from the same side on both faces. */
@SideOnly(Side.CLIENT)
public class GlassPaneCTBehaviour extends SimpleCTBehaviour {

    public GlassPaneCTBehaviour(CTShift... sheets) {
        super(sheets);
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock();
    }

    @Override
    protected boolean reverseUVsHorizontally(IBlockState state, EnumFacing face) {
        return face.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE;
    }
}

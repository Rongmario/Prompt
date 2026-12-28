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
import zone.rong.prompt.content.decoration.girder.GirderBlock;

/** A girder standing as a bare pole runs on up the next one. */
@SideOnly(Side.CLIENT)
public class GirderCTBehaviour extends CTBehaviour {

    private final CTShift pole;

    public GirderCTBehaviour(CTShift pole) {
        this.pole = pole;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        return isPole(state) && face.getAxis().isHorizontal() ? this.pole : null;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock() && isPole(other);
    }

    private static boolean isPole(IBlockState state) {
        return !state.getValue(GirderBlock.X) && !state.getValue(GirderBlock.Z);
    }
}

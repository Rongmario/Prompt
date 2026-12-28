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

/** Casing and what is encased in it joins any block wearing the same casing on that side. */
@SideOnly(Side.CLIENT)
public class EncasedCTBehaviour extends CTBehaviour {

    private final CTShift shift;

    public EncasedCTBehaviour(CTShift shift) {
        this.shift = shift;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        return this.shift;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return ConnectedTextures.sameCasing(state, other, face)
            && !this.isBeingBlocked(state, world, pos, otherPos, face);
    }
}

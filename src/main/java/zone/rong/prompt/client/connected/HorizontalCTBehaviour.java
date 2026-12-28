/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;

/** A block whose sides run on sideways, and whose ends may join with their own texture. */
@SideOnly(Side.CLIENT)
public class HorizontalCTBehaviour extends CTBehaviour {

    private final CTShift side;
    private final @Nullable CTShift end;

    public HorizontalCTBehaviour(CTShift side, @Nullable CTShift end) {
        this.side = side;
        this.end = end;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        return face.getAxis().isHorizontal() ? this.side : this.end;
    }
}

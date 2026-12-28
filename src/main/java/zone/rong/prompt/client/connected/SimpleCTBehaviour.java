/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** One sheet on every face, or one of several picked for the position. */
@SideOnly(Side.CLIENT)
public class SimpleCTBehaviour extends CTBehaviour {

    private final CTShift[] sheets;

    public SimpleCTBehaviour(CTShift... sheets) {
        this.sheets = sheets;
    }

    @Override
    public CTShift getShift(IBlockState state, EnumFacing face) {
        return this.sheets[0];
    }

    @Override
    public CTShift getShift(IBlockState state, EnumFacing face, TextureAtlasSprite sprite, long rand) {
        return this.sheets[(int) Math.floorMod(rand, (long) this.sheets.length)];
    }
}

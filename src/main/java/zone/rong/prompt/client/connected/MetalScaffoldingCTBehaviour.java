/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.decoration.palettes.ScaffoldBlock;

/** Scaffolding hanging in the air joins sideways, inside and out. */
@SideOnly(Side.CLIENT)
public class MetalScaffoldingCTBehaviour extends HorizontalCTBehaviour {

    private final CTShift inside;

    public MetalScaffoldingCTBehaviour(CTShift outside, CTShift inside, CTShift end) {
        super(outside, end);
        this.inside = inside;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face, TextureAtlasSprite sprite,
                                      long rand) {
        return face.getAxis().isHorizontal() && sprite == this.inside.originalSprite()
            ? this.inside : this.getShift(state, face);
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return super.connectsTo(state, other, world, pos, otherPos, face)
            && state.getValue(ScaffoldBlock.BOTTOM) && other.getValue(ScaffoldBlock.BOTTOM);
    }

    @Override
    protected boolean isBeingBlocked(IBlockState state, IBlockAccess world, BlockPos pos,
                                     BlockPos otherPos, EnumFacing face) {
        return face.getAxis().isVertical() && super.isBeingBlocked(state, world, pos, otherPos, face);
    }
}

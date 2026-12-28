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
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;

/** Runs the walls of one tank together, inside and out. */
public class FluidTankCTBehaviour extends HorizontalCTBehaviour {

    /** The inside of the lid and floor, seen through the windows. */
    private final CTShift inner;

    public FluidTankCTBehaviour(CTShift side, CTShift top, CTShift inner) {
        super(side, top);
        this.inner = inner;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face, TextureAtlasSprite sprite, long rand) {
        if (face.getAxis().isVertical() && this.inner.originalSprite() == sprite) {
            return this.inner;
        }
        return super.getShift(state, face, sprite, rand);
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock() && FluidTankBlock.isJoined(world, pos, otherPos);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * Stairs of one of Create's stones. 1.12.2 stairs take the block they are cut from, which is what
 * decides their sound and particles.
 */
public class PaletteStairsBlock extends BlockStairs {

    public PaletteStairsBlock(BlockProperties properties, IBlockState modelState) {
        super(modelState);
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
        this.useNeighborBrightness = true;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, FACING, HALF, SHAPE);
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return Surroundings.fill(state, world, pos);
    }
}

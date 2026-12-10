/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.backport.block.BlockProperties;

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
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.Block;
import net.minecraft.block.BlockWall;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A wall of one of Create's stones.
 */
public class PaletteWallBlock extends BlockWall {

    public PaletteWallBlock(BlockProperties properties, Block modelBlock) {
        super(modelBlock);
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }
}

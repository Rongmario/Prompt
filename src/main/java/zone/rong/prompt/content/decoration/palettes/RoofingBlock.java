/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.state.BlockStateContainer;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/** A full block of copper shingles or tiles. */
public class RoofingBlock extends BaseBlock {

    public RoofingBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this);
    }
}

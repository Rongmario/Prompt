/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.encasing;

import net.minecraft.block.state.BlockStateContainer;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * A casing. Plain decoration on its own, and the material an encased component is named after.
 */
public class CasingBlock extends BaseBlock {

    public CasingBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this);
    }
}

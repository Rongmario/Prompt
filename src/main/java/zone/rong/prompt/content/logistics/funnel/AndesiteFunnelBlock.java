/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;

public class AndesiteFunnelBlock extends FunnelBlock {

    public AndesiteFunnelBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public IBlockState getEquivalentBeltFunnel(IBlockState state) {
        return AllBlocks.ANDESITE_BELT_FUNNEL.get().getDefaultState()
            .withProperty(BeltFunnelBlock.HORIZONTAL_FACING, this.getFacing(state));
    }
}

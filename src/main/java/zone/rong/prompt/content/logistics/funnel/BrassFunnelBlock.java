/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;

public class BrassFunnelBlock extends FunnelBlock {

    public BrassFunnelBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public IBlockState getEquivalentBeltFunnel(IBlockState state) {
        return AllBlocks.BRASS_BELT_FUNNEL.get().getDefaultState()
            .withProperty(BeltFunnelBlock.HORIZONTAL_FACING, this.getFacing(state));
    }
}

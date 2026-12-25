/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

public class SmartChuteBlockEntity extends ChuteBlockEntity {

    private FilteringBehaviour filtering;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this));
        super.addBehaviours(behaviours);
    }

    @Override
    public boolean canAcceptItem(ItemStack stack) {
        return super.canAcceptItem(stack) && this.filtering.test(stack);
    }

    @Override
    protected boolean canActivate() {
        IBlockState state = this.getBlockState();
        return !(state.getBlock() instanceof SmartChuteBlock)
            || !state.getValue(SmartChuteBlock.POWERED);
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import zone.rong.prompt.foundation.item.ExtractionCountMode;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

public class SmartChuteBlockEntity extends ChuteBlockEntity {

    private FilteringBehaviour filtering;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.smartChute())
            .withCallback(stack -> this.versions.reset())
            .showCountWhen(this::isExtracting));
        super.addBehaviours(behaviours);
    }

    /** Whether items are pulled from a container, the only case the amount applies to. */
    private boolean isExtracting() {
        BlockPos source = this.getItemMotion() < 0 ? this.pos.up() : this.pos.down();
        IBlockState state = this.world.getBlockState(source);
        return !(state.getBlock() instanceof AbstractChuteBlock)
            && !state.getBlock().isReplaceable(this.world, source);
    }

    @Override
    protected int getExtractionAmount() {
        return this.isExtracting() ? this.filtering.getAmount() : super.getExtractionAmount();
    }

    @Override
    protected ExtractionCountMode getExtractionMode() {
        return this.filtering.isUpTo() || !this.isExtracting() ? ExtractionCountMode.UPTO
            : ExtractionCountMode.EXACTLY;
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

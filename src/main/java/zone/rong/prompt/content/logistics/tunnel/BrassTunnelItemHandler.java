/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * The brass tunnel's one distribution slot. Without anything to distribute to, the slot is the
 * belt's own inventory.
 */
public class BrassTunnelItemHandler implements IItemHandler {

    private final BrassTunnelBlockEntity tunnel;

    public BrassTunnelItemHandler(BrassTunnelBlockEntity tunnel) {
        this.tunnel = tunnel;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.tunnel.getStackToDistribute();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.tunnel.hasDistributionBehaviour()) {
            IItemHandler belt = this.tunnel.getBeltCapability();
            return belt == null ? stack : belt.insertItem(slot, stack, simulate);
        }
        if (!this.tunnel.canTakeItems()) {
            return stack;
        }
        ItemStack remainder = ItemStack.EMPTY;
        if (stack.getCount() > stack.getMaxStackSize()) {
            remainder = stack.copy();
            remainder.shrink(stack.getMaxStackSize());
        }
        if (!simulate) {
            ItemStack accepted = stack.copy();
            accepted.setCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
            this.tunnel.setStackToDistribute(accepted, null);
        }
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        IItemHandler belt = this.tunnel.getBeltCapability();
        return belt == null ? ItemStack.EMPTY : belt.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        ItemStack held = this.tunnel.getStackToDistribute();
        return held.isEmpty() ? 64 : held.getMaxStackSize();
    }
}

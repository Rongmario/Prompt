/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

public class ItemCountDisplaySource extends SingleLineDisplaySource {

    public ItemCountDisplaySource() {
        super("count_items");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SmartObserverBlockEntity;
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return "numeric";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof SmartObserverBlockEntity observer)) {
            return "0";
        }
        InvManipulationBehaviour inventories =
            observer.getBehaviour(InvManipulationBehaviour.EXTRACT);
        FilteringBehaviour filtering = observer.getBehaviour(FilteringBehaviour.TYPE);
        if (inventories == null || !inventories.hasInventory()) {
            return "0";
        }
        IItemHandler handler = inventories.getInventory();
        long collected = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty() || (filtering != null && !filtering.test(stack))) {
                continue;
            }
            collected += stack.getCount();
        }
        return String.valueOf(collected);
    }
}

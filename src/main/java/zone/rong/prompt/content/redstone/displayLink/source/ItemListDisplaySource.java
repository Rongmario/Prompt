/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.ValueListDisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

public class ItemListDisplaySource extends ValueListDisplaySource {

    public ItemListDisplaySource() {
        super("list_items");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SmartObserverBlockEntity;
    }

    @Override
    protected List<Entry> provideEntries(DisplayLinkContext context, int maxRows) {
        if (!(context.getSourceBlockEntity() instanceof SmartObserverBlockEntity observer)) {
            return List.of();
        }
        InvManipulationBehaviour inventories =
            observer.getBehaviour(InvManipulationBehaviour.EXTRACT);
        FilteringBehaviour filtering = observer.getBehaviour(FilteringBehaviour.TYPE);
        if (inventories == null || !inventories.hasInventory()) {
            return List.of();
        }
        IItemHandler handler = inventories.getInventory();
        Map<String, Long> counts = new HashMap<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty() && filtering.test(stack)) {
                counts.merge(stack.getDisplayName(), (long) stack.getCount(), Long::sum);
            }
        }
        return counts.entrySet().stream()
            .map(entry -> new Entry(entry.getValue(), entry.getKey()))
            .sorted(Comparator.comparingLong(Entry::value).reversed()
                .thenComparing(Entry::name))
            .limit(maxRows)
            .toList();
    }
}

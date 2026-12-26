/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.Train;

/** Wait for the cargo to hold more, fewer or exactly so many of an item or of full stacks. */
public class ItemThresholdCondition extends CargoThresholdCondition {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "item_threshold");
    }

    @Override
    protected long measure(Train train) {
        FilterItemStack filter = FilterItemStack.of(new ItemStack(this.data.getCompoundTag("Item")));
        boolean stacks = this.data.getInteger("Measure") == 1;
        long[] found = new long[1];
        for (Carriage carriage : train.carriages) {
            carriage.withCargo(items -> {
                for (int slot = 0; slot < items.getSlots(); slot++) {
                    ItemStack stack = items.getStackInSlot(slot);
                    if (stack.isEmpty() || !filter.test(stack)) {
                        continue;
                    }
                    if (!stacks) {
                        found[0] += stack.getCount();
                    } else if (stack.getCount() == stack.getMaxStackSize()) {
                        found[0]++;
                    }
                }
            });
        }
        return found[0];
    }

    @Override
    protected String unitName() {
        return PromptLang.translateDirect("display_text.condition."
            + (this.data.getInteger("Measure") == 1 ? "stacks" : "items")).getString();
    }
}

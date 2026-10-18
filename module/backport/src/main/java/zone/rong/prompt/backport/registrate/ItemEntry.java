/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.registrate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class ItemEntry<T extends Item> extends RegistryEntry<T> {

    ItemEntry(ResourceLocation id, T value) {
        super(id, value);
    }

    public ItemStack asStack() {
        return new ItemStack(this.get());
    }

    public ItemStack asStack(int count) {
        return new ItemStack(this.get(), count);
    }

    public boolean isIn(ItemStack stack) {
        return stack.getItem() == this.get();
    }
}

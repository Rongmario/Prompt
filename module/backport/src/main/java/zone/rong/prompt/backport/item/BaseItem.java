/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.item;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * An {@link Item} built from {@link ItemProperties}, so a ported item whose constructor reads
 * {@code super(properties)} needs no change. Create's bare {@code Item::new} sites become
 * {@code BaseItem::new}.
 */
public class BaseItem extends Item {

    private final ItemProperties properties;

    public BaseItem(ItemProperties properties) {
        this.properties = properties;
        properties.applyTo(this);
    }

    public ItemProperties properties() {
        return this.properties;
    }

    @Override
    public EnumRarity getForgeRarity(ItemStack stack) {
        return this.properties.rarityValue();
    }

    @Override
    public int getItemBurnTime(ItemStack stack) {
        return this.properties.burnTimeValue();
    }
}

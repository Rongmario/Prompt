/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.item;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;

/**
 * How an item behaves, as modern Minecraft's {@code Item.Properties} is. 1.12.2 sets these through
 * setters on the item, so this collects them and applies them in one place.
 */
public final class ItemProperties {

    private int maxStackSize = 64;
    private int durability;
    private EnumRarity rarity = EnumRarity.COMMON;
    private Item craftRemainder;
    private int burnTime = -1;

    public static ItemProperties of() {
        return new ItemProperties();
    }

    public ItemProperties stacksTo(int maxStackSize) {
        this.maxStackSize = maxStackSize;
        return this;
    }

    /**
     * A damageable item stacks to one, which modern Minecraft also enforces.
     */
    public ItemProperties durability(int durability) {
        this.durability = durability;
        this.maxStackSize = 1;
        return this;
    }

    public ItemProperties rarity(EnumRarity rarity) {
        this.rarity = rarity;
        return this;
    }

    public ItemProperties craftRemainder(Item craftRemainder) {
        this.craftRemainder = craftRemainder;
        return this;
    }

    /**
     * How long the item burns for in a furnace, in ticks. 1.12.2 asks the item rather than a data
     * map, so {@link BaseItem} answers with this.
     */
    public ItemProperties burnTime(int ticks) {
        this.burnTime = ticks;
        return this;
    }

    /**
     * Accepted for source parity. 1.12.2 has no lava, and nothing reads it.
     */
    public ItemProperties fireResistant() {
        return this;
    }

    public EnumRarity rarityValue() {
        return this.rarity;
    }

    public int burnTimeValue() {
        return this.burnTime;
    }

    public void applyTo(Item item) {
        item.setMaxStackSize(this.maxStackSize);
        if (this.durability > 0) {
            item.setMaxDamage(this.durability);
        }
        if (this.craftRemainder != null) {
            item.setContainerItem(this.craftRemainder);
        }
    }
}

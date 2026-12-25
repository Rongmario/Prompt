/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.minecraft.item.Item;
import zone.rong.prompt.backport.item.ItemProperties;

/**
 * Builds an item.
 *
 * @param <T> the item type
 * @param <P> what {@link #build()} hands back, so an item declared inside a block builder returns
 *            to it
 */
public final class ItemBuilder<T extends Item, P> extends Builder<T, ItemBuilder<T, P>> {

    private final Function<ItemProperties, T> factory;
    private final P parent;
    private final ItemProperties properties = ItemProperties.of();

    ItemBuilder(Registrate registrate, String name, Function<ItemProperties, T> factory, P parent) {
        super(registrate, name);
        this.factory = factory;
        this.parent = parent;
    }

    public ItemBuilder<T, P> properties(UnaryOperator<ItemProperties> operator) {
        operator.apply(this.properties);
        return this;
    }

    public ItemBuilder<T, P> stacksTo(int maxStackSize) {
        this.properties.stacksTo(maxStackSize);
        return this;
    }

    public ItemBuilder<T, P> durability(int durability) {
        this.properties.durability(durability);
        return this;
    }

    public ItemBuilder<T, P> burnTime(int ticks) {
        this.properties.burnTime(ticks);
        return this;
    }

    /**
     * Accepted and ignored. Item models come from the fetched Create assets rather than from
     * datagen, see {@code docs/research/09-assets.md}.
     */
    public ItemBuilder<T, P> model(Object generator) {
        return this;
    }

    /**
     * Finishes this item and returns to whatever declared it.
     */
    public P build() {
        this.registerNow();
        return this.parent;
    }

    public ItemEntry<T> register() {
        return this.registerNow();
    }

    @Override
    protected ItemBuilder<T, P> self() {
        return this;
    }

    private ItemEntry<T> registerNow() {
        T item = this.factory.apply(this.properties);
        return this.registrate.acceptItem(this, item);
    }
}

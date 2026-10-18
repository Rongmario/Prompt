/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.registrate;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.item.ItemProperties;

/**
 * Builds a block, and optionally the item that places it.
 */
public final class BlockBuilder<T extends Block> extends Builder<T, BlockBuilder<T>> {

    private final Function<BlockProperties, T> factory;
    private Supplier<BlockProperties> initialProperties = () -> BlockProperties.of(Material.ROCK);
    private UnaryOperator<BlockProperties> propertyOperator = UnaryOperator.identity();
    private BlockRenderLayer renderLayer;

    BlockBuilder(Registrate registrate, String name, Function<BlockProperties, T> factory) {
        super(registrate, name);
        this.factory = factory;
    }

    /**
     * Starts from a vanilla block's material, map colour, sound and strength.
     */
    public BlockBuilder<T> initialProperties(Supplier<Block> source) {
        this.requireNotBuilt("initialProperties");
        this.initialProperties = () -> BlockProperties.copyOf(source.get());
        return this;
    }

    public BlockBuilder<T> initialProperties(Material material) {
        this.requireNotBuilt("initialProperties");
        this.initialProperties = () -> BlockProperties.of(material);
        return this;
    }

    /**
     * Composes with any earlier call rather than replacing it, which is what lets a transformer and
     * a declaration both set properties.
     */
    public BlockBuilder<T> properties(UnaryOperator<BlockProperties> operator) {
        this.requireNotBuilt("properties");
        UnaryOperator<BlockProperties> previous = this.propertyOperator;
        this.propertyOperator = properties -> operator.apply(previous.apply(properties));
        return this;
    }

    /**
     * Which layer the block renders on. 1.12.2 asks the block for a {@link BlockRenderLayer}
     * rather than taking a render type supplier.
     */
    public BlockBuilder<T> addLayer(Supplier<BlockRenderLayer> layer) {
        this.renderLayer = layer.get();
        return this;
    }

    /**
     * Accepted and ignored, as are {@link #loot} and {@link #recipe}. Blockstates and models come
     * from the fetched Create assets rather than from datagen, see
     * {@code docs/research/09-assets.md}.
     */
    public BlockBuilder<T> blockstate(Object generator) {
        return this;
    }

    public BlockBuilder<T> loot(Object generator) {
        return this;
    }

    public BlockBuilder<T> recipe(Object generator) {
        return this;
    }

    /**
     * The item that places this block, as a plain {@code ItemBlock}, finished immediately.
     */
    public BlockBuilder<T> simpleItem() {
        return this.item().build();
    }

    public ItemBuilder<ItemBlock, BlockBuilder<T>> item() {
        return this.item((block, properties) -> new ItemBlock(block));
    }

    /**
     * An item of your own. The factory sees the block it places, which every {@code ItemBlock}
     * constructor needs.
     */
    public <I extends ItemBlock> ItemBuilder<I, BlockBuilder<T>> item(
        BiFunction<T, ItemProperties, I> factory) {
        T block = this.buildBlock();
        return new ItemBuilder<>(this.registrate, this.name,
            properties -> factory.apply(block, properties), this);
    }

    public BlockEntry<T> register() {
        return this.registrate.acceptBlock(this, this.buildBlock(), this.renderLayer);
    }

    @Override
    protected BlockBuilder<T> self() {
        return this;
    }

    /**
     * Declaring an item builds the block, because an {@code ItemBlock} needs it. So a property set
     * after that point would be silently ignored, which is worth failing on instead.
     */
    private void requireNotBuilt(String method) {
        if (this.registrate.builtBlock(this) != null) {
            throw new IllegalStateException(
                this.id() + ": " + method + " was called after item(), so it would have no effect");
        }
    }

    /**
     * The block is built once and cached, because {@link #item} needs it before
     * {@link #register()} runs.
     */
    private T buildBlock() {
        T existing = this.registrate.builtBlock(this);
        if (existing != null) {
            return existing;
        }
        T block = this.factory.apply(this.propertyOperator.apply(this.initialProperties.get()));
        this.registrate.cacheBlock(this, block);
        return block;
    }
}

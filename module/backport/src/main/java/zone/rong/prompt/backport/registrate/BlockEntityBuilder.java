/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.registrate;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.backport.blockentity.BlockEntityType;

/**
 * Builds a block entity type.
 *
 * <p>There is no {@code renderer} or {@code visual} here on purpose. Binding a renderer loads
 * client-only classes, and on 1.12.2 a call site in a class the server also initialises would
 * resolve them and fail. Renderers are bound from a client-only class instead, through
 * {@code BlockEntityRenderers.register}. See {@code docs/divergences.md}.
 */
public final class BlockEntityBuilder<T extends TileEntity>
    extends Builder<BlockEntityType<T>, BlockEntityBuilder<T>> {

    private final Supplier<T> factory;
    private final Set<Block> validBlocks = new LinkedHashSet<>();

    BlockEntityBuilder(Registrate registrate, String name, Supplier<T> factory) {
        super(registrate, name);
        this.factory = factory;
    }

    /**
     * Which blocks this type belongs to. 1.12.2 does not need the mapping to place a tile entity,
     * but Create reads it, and it is what makes an invalid pairing noticeable.
     */
    public BlockEntityBuilder<T> validBlocks(BlockEntry<?>... blocks) {
        for (BlockEntry<?> block : blocks) {
            this.validBlocks.add(block.get());
        }
        return this;
    }

    public BlockEntityBuilder<T> validBlocks(Block... blocks) {
        for (Block block : blocks) {
            this.validBlocks.add(block);
        }
        return this;
    }

    @SuppressWarnings("unchecked")
    public BlockEntityEntry<T> register() {
        // 1.12.2 registers a tile entity by class, and a Supplier does not report what it builds,
        // so one instance is made here purely to read its class. Constructing a block entity
        // outside a world is harmless, which is also why NBT loading needs a no-argument one.
        T probe = this.factory.get();
        BlockEntityType<T> type = new BlockEntityType<>(this.id(),
            (Class<T>) probe.getClass(), this.factory, this.validBlocks);
        return this.registrate.acceptBlockEntity(this, type);
    }

    @Override
    protected BlockEntityBuilder<T> self() {
        return this;
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
 * <p>The class is a parameter rather than something read off a probe instance. 1.12.2 registers a
 * tile entity by class and a {@code Supplier} does not report what it builds, and constructing a
 * Create block entity during class initialisation runs its behaviours with no world.
 *
 * <p>There is no {@code renderer} or {@code visual} here on purpose. Binding a renderer loads
 * client-only classes, and on 1.12.2 a call site in a class the server also initialises would
 * resolve them and fail. Renderers are bound from a client-only class instead, through
 * {@code BlockEntityRenderers.register}. See {@code docs/divergences.md}.
 */
public final class BlockEntityBuilder<T extends TileEntity>
    extends Builder<BlockEntityType<T>, BlockEntityBuilder<T>> {

    private final Class<T> type;
    private final Supplier<T> factory;
    private final Set<Block> validBlocks = new LinkedHashSet<>();

    BlockEntityBuilder(Registrate registrate, String name, Class<T> type, Supplier<T> factory) {
        super(registrate, name);
        this.type = type;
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

    public BlockEntityEntry<T> register() {
        return this.registrate.acceptBlockEntity(this,
            new BlockEntityType<>(this.id(), this.type, this.factory, this.validBlocks));
    }

    @Override
    protected BlockEntityBuilder<T> self() {
        return this;
    }
}

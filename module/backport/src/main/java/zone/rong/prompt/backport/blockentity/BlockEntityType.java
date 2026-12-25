/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.blockentity;

import java.util.Set;
import java.util.function.Supplier;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/**
 * A named kind of block entity, as modern Minecraft's {@code BlockEntityType} is. 1.12.2 registers
 * tile entities by class and has no such object, so this one exists to give ported code something
 * to hold.
 */
public final class BlockEntityType<T extends TileEntity> {

    private final ResourceLocation id;
    private final Class<T> type;
    private final Supplier<T> factory;
    private final Set<Block> validBlocks;

    public BlockEntityType(ResourceLocation id, Class<T> type, Supplier<T> factory, Set<Block> validBlocks) {
        this.id = id;
        this.type = type;
        this.factory = factory;
        this.validBlocks = new ReferenceOpenHashSet<>(validBlocks);
    }

    public ResourceLocation id() {
        return this.id;
    }

    public Class<T> type() {
        return this.type;
    }

    public T create() {
        return this.factory.get();
    }

    public boolean isValid(Block block) {
        return this.validBlocks.isEmpty() || this.validBlocks.contains(block);
    }

    public Set<Block> validBlocks() {
        return this.validBlocks;
    }

    /**
     * The block entity at that position, if it is of this type.
     *
     * @return the block entity, or null when the position holds nothing or something else
     */
    public T getBlockEntity(IBlockAccess world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return this.type.isInstance(blockEntity) ? this.type.cast(blockEntity) : null;
    }

    @Override
    public String toString() {
        return "BlockEntityType[" + this.id + "]";
    }
}

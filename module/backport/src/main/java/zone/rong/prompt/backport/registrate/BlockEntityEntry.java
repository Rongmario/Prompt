/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.blockentity.BlockEntityType;

public final class BlockEntityEntry<T extends TileEntity> extends RegistryEntry<BlockEntityType<T>> {

    BlockEntityEntry(ResourceLocation id, BlockEntityType<T> value) {
        super(id, value);
    }

    public T create() {
        return this.get().create();
    }

    /**
     * @return the block entity at that position when it is of this type, or null
     */
    public T get(IBlockAccess world, BlockPos pos) {
        return this.get().getBlockEntity(world, pos);
    }

    public boolean is(TileEntity blockEntity) {
        return this.get().type().isInstance(blockEntity);
    }
}

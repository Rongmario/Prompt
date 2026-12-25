/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption.storage;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A kind of inventory that can ride a contraption. Register one for a block in
 * {@link zone.rong.prompt.AllMountedStorageTypes}.
 *
 * @param id      what a saved contraption names this type by
 * @param exposed whether the contraption's machines can reach what it holds
 * @param fuel    whether engines may burn what it holds
 */
public record MountedItemStorageType(String id, boolean exposed, boolean fuel, Mounter mounter,
                                     Reader reader) {

    public @Nullable MountedItemStorage mount(World world, IBlockState state, BlockPos pos,
                                              TileEntity blockEntity) {
        return this.mounter.mount(this, world, state, pos, blockEntity);
    }

    public MountedItemStorage read(NBTTagCompound tag) {
        return this.reader.read(this, tag);
    }

    @FunctionalInterface
    public interface Mounter {

        /** Takes a copy of what the block holds, or null if it holds nothing that can ride. */
        @Nullable MountedItemStorage mount(MountedItemStorageType type, World world, IBlockState state,
                                           BlockPos pos, TileEntity blockEntity);
    }

    @FunctionalInterface
    public interface Reader {

        MountedItemStorage read(MountedItemStorageType type, NBTTagCompound tag);
    }
}

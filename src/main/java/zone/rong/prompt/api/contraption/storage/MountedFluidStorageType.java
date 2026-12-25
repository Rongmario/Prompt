/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption.storage;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A kind of tank that can ride a contraption. Register one for a block in
 * {@link zone.rong.prompt.AllMountedStorageTypes}.
 */
public record MountedFluidStorageType(String id, Mounter mounter, Reader reader) {

    public @Nullable MountedFluidStorage mount(World world, IBlockState state, BlockPos pos,
                                               TileEntity blockEntity) {
        return this.mounter.mount(this, world, state, pos, blockEntity);
    }

    public MountedFluidStorage read(NBTBase tag) {
        return this.reader.read(this, tag);
    }

    @FunctionalInterface
    public interface Mounter {

        /** Takes a copy of what the block holds, or null if this block does not carry it. */
        @Nullable MountedFluidStorage mount(MountedFluidStorageType type, World world, IBlockState state,
                                            BlockPos pos, TileEntity blockEntity);
    }

    @FunctionalInterface
    public interface Reader {

        MountedFluidStorage read(MountedFluidStorageType type, NBTBase tag);
    }
}

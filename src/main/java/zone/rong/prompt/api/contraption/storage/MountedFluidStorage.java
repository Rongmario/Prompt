/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption.storage;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

import zone.rong.prompt.content.contraptions.StructureTransform;

/** One tank, or one formed tank structure, riding a contraption. */
public abstract class MountedFluidStorage {

    private final MountedFluidStorageType type;

    protected MountedFluidStorage(MountedFluidStorageType type) {
        this.type = type;
    }

    public final MountedFluidStorageType type() {
        return this.type;
    }

    public abstract FluidTank[] getTanks();

    /**
     * Pours what was carried back, once every block has landed.
     *
     * @return what found no room, or null when there is none
     */
    public abstract @Nullable FluidStack unmount(World world, BlockPos localPos, StructureTransform transform);

    /** Takes what another tank had no room for, shrinking the stack by what fits. */
    public void pour(World world, BlockPos localPos, StructureTransform transform, FluidStack contents) {}

    public abstract NBTBase write();
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;

/**
 * The fluid half of {@link MountedStorage}. Only Create's fluid tank rides along as storage, and a
 * column of them is mounted once, through the lowest block that holds the fluid.
 */
public class MountedFluidStorage {

    private static final String CAPACITY_KEY = "Capacity";

    private final FluidTank[] tanks;
    private final CombinedTankWrapper handler;

    public MountedFluidStorage(FluidTankBlockEntity blockEntity) {
        FluidTank source = blockEntity.getTank();
        FluidStack contents = source.getFluid();
        this.tanks = new FluidTank[] {
            new FluidTank(contents == null ? null : contents.copy(), source.getCapacity()) };
        this.handler = new CombinedTankWrapper(this.tanks);
    }

    private MountedFluidStorage(FluidTank[] tanks) {
        this.tanks = tanks;
        this.handler = new CombinedTankWrapper(tanks);
    }

    public static MountedFluidStorage read(NBTTagList list) {
        FluidTank[] tanks = new FluidTank[list.tagCount()];
        for (int index = 0; index < tanks.length; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            tanks[index] = new FluidTank(entry.getInteger(CAPACITY_KEY));
            tanks[index].readFromNBT(entry);
        }
        return new MountedFluidStorage(tanks);
    }

    public IFluidHandler getHandler() {
        return this.handler;
    }

    /** Puts what the tank holds now into the block that has just been placed back. */
    public void unmount(TileEntity blockEntity) {
        if (blockEntity instanceof FluidTankBlockEntity tank && this.tanks.length == 1) {
            FluidStack contents = this.tanks[0].getFluid();
            tank.getTank().setFluid(contents == null ? null : contents.copy());
        }
    }

    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        for (FluidTank tank : this.tanks) {
            NBTTagCompound entry = tank.writeToNBT(new NBTTagCompound());
            entry.setInteger(CAPACITY_KEY, tank.getCapacity());
            list.appendTag(entry);
        }
        return list;
    }
}

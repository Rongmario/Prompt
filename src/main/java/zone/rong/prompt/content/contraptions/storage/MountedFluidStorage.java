/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;

/**
 * The fluid half of {@link MountedStorage}. Each of the block's tanks is copied into one of ours,
 * so a tank that rides along keeps its capacity as well as its contents.
 */
public class MountedFluidStorage {

    private static final Capability<IFluidHandler> CAPABILITY =
        CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;

    private static final String CAPACITY_KEY = "Capacity";

    private final FluidTank[] tanks;
    private final CombinedTankWrapper handler;

    public MountedFluidStorage(TileEntity blockEntity) {
        IFluidHandler source = capability(blockEntity);
        IFluidTankProperties[] properties =
            source == null ? new IFluidTankProperties[0] : source.getTankProperties();

        this.tanks = new FluidTank[properties.length];
        for (int index = 0; index < properties.length; index++) {
            IFluidTankProperties property = properties[index];
            FluidStack contents = property.getContents();
            this.tanks[index] = new FluidTank(contents == null ? null : contents.copy(),
                property.getCapacity());
        }
        this.handler = new CombinedTankWrapper(this.tanks);
    }

    private MountedFluidStorage(FluidTank[] tanks) {
        this.tanks = tanks;
        this.handler = new CombinedTankWrapper(tanks);
    }

    public static boolean canUseAsStorage(@Nullable TileEntity blockEntity) {
        IFluidHandler handler = capability(blockEntity);
        return handler != null && handler.getTankProperties().length > 0;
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

    private static @Nullable IFluidHandler capability(@Nullable TileEntity blockEntity) {
        return blockEntity == null ? null : blockEntity.getCapability(CAPABILITY, null);
    }

    public IFluidHandler getHandler() {
        return this.handler;
    }

    /**
     * Pours what the tanks hold now into the block that has just been placed back. The target is
     * emptied first, because its own data was restored from the capture and is stale by now.
     */
    public void unmount(TileEntity blockEntity) {
        IFluidHandler target = capability(blockEntity);
        if (target == null) {
            return;
        }
        target.drain(Integer.MAX_VALUE, true);
        for (FluidTank tank : this.tanks) {
            FluidStack contents = tank.getFluid();
            if (contents != null) {
                target.fill(contents.copy(), true);
            }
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

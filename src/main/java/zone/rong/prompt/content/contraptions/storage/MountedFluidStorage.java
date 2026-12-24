/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.fluids.tank.CreativeFluidTankBlockEntity;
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

    /**
     * Pours what the tank holds now back into its column, once every block of it has landed. A turn
     * can stand the column on its head or lay it flat, so each block fills whichever tank it is
     * part of now. A creative tank keeps the fluid it was captured with.
     */
    public void unmount(World world, BlockPos localPos, StructureTransform transform) {
        if (world.getTileEntity(transform.apply(localPos)) instanceof CreativeFluidTankBlockEntity tank) {
            FluidStack contents = tank.getTank().getFluid();
            tank.getTank().setFluid(null);
            tank.getController().getTank().setFluid(contents);
            return;
        }
        if (this.tanks.length != 1 || this.tanks[0].getFluid() == null) {
            return;
        }
        FluidStack contents = this.tanks[0].getFluid().copy();
        int height = this.tanks[0].getCapacity() / FluidTankBlockEntity.CAPACITY_PER_BLOCK;
        for (int y = 0; y < height && contents.amount > 0; y++) {
            if (world.getTileEntity(transform.apply(localPos.up(y))) instanceof FluidTankBlockEntity tank) {
                FluidTankBlockEntity controller = tank.getController();
                controller.lazyTick();
                contents.amount -= controller.getTank().fill(contents, true);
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

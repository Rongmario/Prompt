/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import javax.annotation.Nullable;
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
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/**
 * The fluid half of {@link MountedStorage}. Only Create's fluid tank rides along as storage, and a
 * column of them is mounted once, through the lowest block that holds the fluid.
 */
public class MountedFluidStorage {

    private static final String CAPACITY_KEY = "Capacity";
    private static final String HEIGHT_KEY = "Height";

    /** What a block of tank held before the capacity became a setting. */
    private static final int OLD_CAPACITY = 8_000;

    private final FluidTank[] tanks;
    private final CombinedTankWrapper handler;

    /** How many blocks of tank were captured, whatever a block of tank holds by now. */
    private final int columnHeight;

    public MountedFluidStorage(FluidTankBlockEntity blockEntity) {
        FluidTank source = blockEntity.getTank();
        FluidStack contents = source.getFluid();
        this.tanks = new FluidTank[] {
            new FluidTank(contents == null ? null : contents.copy(), source.getCapacity()) };
        this.handler = new CombinedTankWrapper(this.tanks);
        this.columnHeight = blockEntity.getColumnHeight();
    }

    private MountedFluidStorage(FluidTank[] tanks, int columnHeight) {
        this.tanks = tanks;
        this.columnHeight = columnHeight;
        this.handler = new CombinedTankWrapper(tanks);
    }

    public static MountedFluidStorage read(NBTTagList list) {
        FluidTank[] tanks = new FluidTank[list.tagCount()];
        int height = 0;
        for (int index = 0; index < tanks.length; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            tanks[index] = new FluidTank(entry.getInteger(CAPACITY_KEY));
            tanks[index].readFromNBT(entry);
            height = entry.hasKey(HEIGHT_KEY) ? entry.getInteger(HEIGHT_KEY)
                : tanks[index].getCapacity() / OLD_CAPACITY;
        }
        return new MountedFluidStorage(tanks, height);
    }

    public IFluidHandler getHandler() {
        return this.handler;
    }

    /**
     * Pours what the tank holds now back into its column, once every block of it has landed. A turn
     * can stand the column on its head or lay it flat, so each block fills whichever tank it is
     * part of now. A creative tank keeps the fluid it was captured with.
     *
     * @return what found no room, or null when there is none
     */
    @Nullable
    public FluidStack unmount(World world, BlockPos localPos, StructureTransform transform) {
        if (world.getTileEntity(transform.apply(localPos)) instanceof CreativeFluidTankBlockEntity tank) {
            if (tank.getController() instanceof CreativeFluidTankBlockEntity controller) {
                FluidStack contents = tank.getTank().getFluid();
                tank.getTank().setFluid(null);
                controller.getTank().setFluid(contents);
            }
            return null;
        }
        if (this.tanks.length != 1 || this.tanks[0].getFluid() == null) {
            return null;
        }
        FluidStack contents = this.tanks[0].getFluid().copy();
        this.pour(world, localPos, transform, contents);
        return contents.amount > 0 ? contents : null;
    }

    /** Fills the tanks this column's blocks are part of now, taking what fits off the stack. */
    void pour(World world, BlockPos localPos, StructureTransform transform, FluidStack contents) {
        for (int y = 0; y < this.columnHeight && contents.amount > 0; y++) {
            if (world.getTileEntity(transform.apply(localPos.up(y))) instanceof FluidTankBlockEntity tank) {
                FluidTankBlockEntity controller = tank.getController();
                controller.lazyTick();
                contents.amount -= controller.getTank().fill(contents, true);
            }
        }
    }

    /**
     * Leaves the fluid in the blocks it came with. A block on top of a tank of something else serves
     * that tank, and has its own fluid back once the two are apart.
     */
    void keep(World world, BlockPos localPos, StructureTransform transform, FluidStack contents) {
        for (int y = 0; y < this.columnHeight && contents.amount > 0; y++) {
            if (world.getTileEntity(transform.apply(localPos.up(y))) instanceof FluidTankBlockEntity tank
                && !tank.isController()) {
                tank.getTank().setCapacity(FluidsConfig.FLUID_TANK_CAPACITY);
                contents.amount -= tank.getTank().fill(contents, true);
            }
        }
    }

    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        for (FluidTank tank : this.tanks) {
            NBTTagCompound entry = tank.writeToNBT(new NBTTagCompound());
            entry.setInteger(CAPACITY_KEY, tank.getCapacity());
            entry.setInteger(HEIGHT_KEY, this.columnHeight);
            list.appendTag(entry);
        }
        return list;
    }
}

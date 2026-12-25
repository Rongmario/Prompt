/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.api.contraption.storage.SyncedMountedStorage;
import net.minecraft.nbt.NBTBase;
import zone.rong.prompt.api.contraption.storage.MountedFluidStorage;
import zone.rong.prompt.api.contraption.storage.MountedFluidStorageType;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.contraptions.StructureTransform;

/**
 * The fluid half of {@link zone.rong.prompt.api.contraption.storage.MountedItemStorage}. Only Create's fluid tank rides along as storage, and a
 * multiblock of them is mounted once, through its controller.
 */
public class TankMountedStorage extends MountedFluidStorage implements SyncedMountedStorage {

    private static final String CAPACITY_KEY = "Capacity";
    private static final String HEIGHT_KEY = "Height";
    private static final String WIDTH_KEY = "Width";
    private static final String CREATIVE_KEY = "Creative";

    /** What a block of tank held before the capacity became a setting. */
    private static final int OLD_CAPACITY = 8_000;

    private final FluidTank[] tanks;
    private @Nullable FluidStack synced;

    /** The box of tanks that was captured, whatever a block of tank holds by now. */
    private final int height;
    private final int width;

    public TankMountedStorage(MountedFluidStorageType type, FluidTankBlockEntity blockEntity) {
        super(type);
        FluidTank source = blockEntity.getTank();
        this.tanks = new FluidTank[] {
            create(blockEntity instanceof CreativeFluidTankBlockEntity, source.getCapacity()) };
        FluidStack contents = source.getFluid();
        this.tanks[0].setFluid(contents == null ? null : contents.copy());
        this.height = blockEntity.getHeight();
        this.width = blockEntity.getWidth();
        this.markClean();
    }

    private TankMountedStorage(MountedFluidStorageType type, FluidTank[] tanks, int height, int width) {
        super(type);
        this.tanks = tanks;
        this.height = height;
        this.width = width;
        this.markClean();
    }

    private static FluidTank create(boolean creative, int capacity) {
        return creative ? new CreativeFluidTankBlockEntity.Endless(capacity, fluid -> {})
            : new FluidTank(capacity);
    }

    public static TankMountedStorage read(MountedFluidStorageType type, NBTBase tag) {
        NBTTagList list = (NBTTagList) tag;
        FluidTank[] tanks = new FluidTank[list.tagCount()];
        int height = 0;
        int width = 1;
        for (int index = 0; index < tanks.length; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            tanks[index] = create(entry.getBoolean(CREATIVE_KEY), entry.getInteger(CAPACITY_KEY));
            tanks[index].readFromNBT(entry);
            height = entry.hasKey(HEIGHT_KEY) ? entry.getInteger(HEIGHT_KEY)
                : tanks[index].getCapacity() / OLD_CAPACITY;
            width = Math.max(1, entry.getInteger(WIDTH_KEY));
        }
        return new TankMountedStorage(type, tanks, height, width);
    }

    @Override
    public boolean isDirty() {
        FluidStack now = this.tanks[0].getFluid();
        return now == null ? this.synced != null : !now.isFluidStackIdentical(this.synced);
    }

    @Override
    public void markClean() {
        FluidStack now = this.tanks[0].getFluid();
        this.synced = now == null ? null : now.copy();
    }

    @Override
    public void afterSync(TileEntity blockEntity) {
        if (blockEntity instanceof FluidTankBlockEntity tank) {
            FluidStack now = this.tanks[0].getFluid();
            tank.getTank().setFluid(now == null ? null : now.copy());
        }
    }

    @Override
    public FluidTank[] getTanks() {
        return this.tanks;
    }

    /**
     * Pours what was carried back into the tanks, once every block has landed. A creative tank
     * keeps its fluid in its own save data, so nothing is poured for it.
     *
     * @return what found no room, or null when there is none
     */
    @Override
    @Nullable
    public FluidStack unmount(World world, BlockPos localPos, StructureTransform transform) {
        if (this.tanks.length != 1 || this.tanks[0] instanceof CreativeFluidTankBlockEntity.Endless
            || this.tanks[0].getFluid() == null) {
            return null;
        }
        FluidStack contents = this.tanks[0].getFluid().copy();
        this.pour(world, localPos, transform, contents);
        return contents.amount > 0 ? contents : null;
    }

    /** Fills the tanks these blocks are part of now, taking what fits off the stack. */
    @Override
    public void pour(World world, BlockPos localPos, StructureTransform transform, FluidStack contents) {
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                for (int z = 0; z < this.width; z++) {
                    BlockPos pos = transform.apply(localPos.add(x, y, z));
                    if (contents.amount > 0
                        && world.getTileEntity(pos) instanceof FluidTankBlockEntity tank
                        && !(tank instanceof CreativeFluidTankBlockEntity)
                        && tank.getControllerBlockEntity() != null) {
                        contents.amount -=
                            tank.getControllerBlockEntity().getTank().fill(contents, true);
                    }
                }
            }
        }
    }

    @Override
    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        for (FluidTank tank : this.tanks) {
            NBTTagCompound entry = tank.writeToNBT(new NBTTagCompound());
            entry.setInteger(CAPACITY_KEY, tank.getCapacity());
            entry.setInteger(HEIGHT_KEY, this.height);
            entry.setInteger(WIDTH_KEY, this.width);
            entry.setBoolean(CREATIVE_KEY, tank instanceof CreativeFluidTankBlockEntity.Endless);
            list.appendTag(entry);
        }
        return list;
    }
}

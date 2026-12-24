/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.tank;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/**
 * A fluid tank. A column of them shares the storage of the lowest one, so stacking tanks makes a
 * bigger tank.
 *
 * <p>Create's tank is a proper multiblock, up to three by three wide and thirty-two tall, with its
 * own connectivity handler, a boiler attached to it and a gauge on the side. Prompt shares a
 * vertical column only. See {@code docs/divergences.md}.
 */
public class FluidTankBlockEntity extends SmartBlockEntity {

    /** What one tank block holds, matching Create's default. */
    public static final int CAPACITY_PER_BLOCK = 8000;

    /** How tall a column may grow before it stops counting. */
    public static final int MAX_HEIGHT = 32;

    private final SmartFluidTank tank =
        new SmartFluidTank(CAPACITY_PER_BLOCK, fluid -> this.onFluidChanged());

    private int columnHeight = 1;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote) {
            this.updateColumn();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote) {
            this.updateColumn();
        }
    }

    private void onFluidChanged() {
        this.markDirty();
        this.sendData();
    }

    /** The lowest tank of this column, which is the one that holds the fluid. */
    public FluidTankBlockEntity getController() {
        BlockPos search = this.pos;
        for (int steps = 0; steps < MAX_HEIGHT; steps++) {
            TileEntity below = this.world.getTileEntity(search.down());
            if (!(below instanceof FluidTankBlockEntity)) {
                break;
            }
            search = search.down();
        }
        TileEntity blockEntity = this.world.getTileEntity(search);
        return blockEntity instanceof FluidTankBlockEntity tank ? tank : this;
    }

    public boolean isController() {
        return this.getController() == this;
    }

    /**
     * Sizes the tank to the column, then takes in what the blocks above still hold from when they
     * were not part of it. Those holding another fluid keep it until they stand apart again.
     */
    private void updateColumn() {
        if (!this.isController()) {
            return;
        }
        int height = 1;
        while (height < MAX_HEIGHT
            && this.world.getTileEntity(this.pos.up(height)) instanceof FluidTankBlockEntity) {
            height++;
        }
        int capacity = height * CAPACITY_PER_BLOCK;
        if (this.columnHeight != height || this.tank.getCapacity() != capacity) {
            this.columnHeight = height;
            this.tank.setCapacity(capacity);
            FluidStack held = this.tank.getFluid();
            if (held != null && held.amount > capacity) {
                held.amount = capacity;
            }
            this.markDirty();
            this.sendData();
        }
        for (int y = 1; y < height; y++) {
            if (this.world.getTileEntity(this.pos.up(y)) instanceof FluidTankBlockEntity part
                && part.getClass() == this.getClass() && !part.tank.isEmpty()) {
                part.tank.drain(this.tank.fill(part.tank.getFluid(), true), true);
            }
        }
    }

    /** This block is going, so what no longer fits below it moves to the tanks above. */
    void splitColumn() {
        FluidTankBlockEntity controller = this.getController();
        int kept = (this.pos.getY() - controller.pos.getY()) * CAPACITY_PER_BLOCK;
        int excess = controller.tank.getFluidAmount() - kept;
        if (excess <= 0
            || !(this.world.getTileEntity(this.pos.up()) instanceof FluidTankBlockEntity above)
            || above.getClass() != controller.getClass()) {
            return;
        }
        int height = 1;
        while (height < MAX_HEIGHT
            && this.world.getTileEntity(this.pos.up(height + 1)) instanceof FluidTankBlockEntity) {
            height++;
        }
        above.tank.setCapacity(height * CAPACITY_PER_BLOCK);
        above.tank.fill(controller.tank.drain(excess, true), true);
    }

    public SmartFluidTank getTank() {
        return this.tank;
    }

    public int getColumnHeight() {
        return this.columnHeight;
    }

    /** How full the column is, for the window. */
    public float getFillLevel() {
        FluidStack held = this.tank.getFluid();
        return held == null || this.tank.getCapacity() == 0 ? 0
            : (float) held.amount / this.tank.getCapacity();
    }

    @Nullable
    public FluidStack getRenderedFluid() {
        return this.tank.getFluid();
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                .cast(this.getController().tank);
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Tank", this.tank.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Height", this.columnHeight);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.columnHeight = Math.max(1, tag.getInteger("Height"));
        this.tank.setCapacity(this.columnHeight * CAPACITY_PER_BLOCK);
        this.tank.readFromNBT(tag.getCompoundTag("Tank"));
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.drain;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

/**
 * An item drain. A container put on it is emptied into its tank, and the empty container comes
 * back out of the same slot.
 *
 * <p>Create's drain takes items off a belt, rolls them across its top and hands them on to the
 * next belt. Prompt empties whatever is inserted and leaves it in the slot for the next machine to
 * take. See {@code docs/divergences.md}.
 */
public class ItemDrainBlockEntity extends SmartBlockEntity {

    public static final int CAPACITY = 1000;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ItemDrainBlockEntity.this.markDirty();
            ItemDrainBlockEntity.this.sendData();
        }
    };

    private SmartFluidTankBehaviour tank;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.tank = SmartFluidTankBehaviour.single(this, CAPACITY);
        behaviours.add(this.tank);
    }

    public SmartFluidTankBehaviour getTank() {
        return this.tank;
    }

    public ItemStack getHeldItem() {
        return this.inventory.getStackInSlot(0);
    }

    @Nullable
    public FluidStack getRenderedFluid() {
        return this.tank.getPrimaryHandler().getFluid();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        ItemStack held = this.inventory.getStackInSlot(0);
        if (held.isEmpty() || FluidUtil.getFluidHandler(held.copy()) == null) {
            return;
        }
        FluidActionResult result = FluidUtil.tryEmptyContainer(held,
            this.tank.getPrimaryHandler(), CAPACITY, null, true);
        if (result.isSuccess()) {
            this.inventory.setStackInSlot(0, result.getResult());
        }
    }

    @Override
    public void remove() {
        if (this.world != null && !this.world.isRemote) {
            ItemStack held = this.inventory.getStackInSlot(0);
            if (!held.isEmpty()) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(this.world,
                    this.pos.getX() + 0.5, this.pos.getY() + 1.0, this.pos.getZ() + 0.5, held);
            }
        }
        super.remove();
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                .cast(this.tank.getCapability());
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Inventory", this.inventory.serializeNBT());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
    }
}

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
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.item.ItemHelper;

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
        ProcessingRecipe recipe = held.isEmpty() ? null : ProcessingRecipes.EMPTYING.find(held);
        if (recipe != null) {
            FluidStack fluid = recipe.getFluidResults().get(0);
            IFluidHandler handler = this.tank.getPrimaryHandler();
            if (handler.fill(fluid.copy(), false) == fluid.amount) {
                handler.fill(fluid.copy(), true);
                List<ItemStack> results = recipe.rollResults(this.world.rand);
                this.inventory.setStackInSlot(0, results.isEmpty() ? ItemStack.EMPTY : results.get(0));
            }
            return;
        }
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
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inventory);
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

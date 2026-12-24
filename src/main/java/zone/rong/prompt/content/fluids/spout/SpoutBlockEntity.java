/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.spout;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

/**
 * A spout. It fills the container held under it, on a depot or a belt.
 *
 * <p>Create drives this off its filling recipes, so a spout can also make honeyed apples and
 * chocolate berries, and it animates the pour. Prompt fills anything Forge calls a fluid container
 * and draws the stream only as a still column. See {@code docs/divergences.md}.
 */
public class SpoutBlockEntity extends SmartBlockEntity {

    public static final int FILLING_TIME = 20;

    public static final int CAPACITY = 1000;

    private SmartFluidTankBehaviour tank;

    private int processingTicks = -1;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.tank = SmartFluidTankBehaviour.single(this, CAPACITY);
        behaviours.add(this.tank);
    }

    public SmartFluidTankBehaviour getTank() {
        return this.tank;
    }

    @Nullable
    public FluidStack getRenderedFluid() {
        return this.tank.getPrimaryHandler().getFluid();
    }

    public int getProcessingTicks() {
        return this.processingTicks;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            if (this.processingTicks > 0) {
                this.processingTicks--;
            }
            return;
        }
        if (this.processingTicks > 0) {
            this.processingTicks--;
            return;
        }
        IItemHandler items = this.getItemsBelow();
        if (items == null || this.tank.getPrimaryHandler().isEmpty()) {
            this.processingTicks = -1;
            return;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.extractItem(slot, 1, true);
            if (stack.isEmpty() || !this.canFill(stack)) {
                continue;
            }
            FluidActionResult result =
                FluidBucketItem.tryFill(stack, this.tank.getPrimaryHandler());
            if (!result.isSuccess()) {
                result = FluidUtil.tryFillContainer(stack, this.tank.getPrimaryHandler(), CAPACITY,
                    null, true);
            }
            if (!result.isSuccess()) {
                continue;
            }
            items.extractItem(slot, 1, false);
            ItemStack filled = result.getResult();
            if (items.insertItem(slot, filled, false).isEmpty()) {
                this.processingTicks = FILLING_TIME;
                this.sendData();
                return;
            }
            net.minecraft.inventory.InventoryHelper.spawnItemStack(this.world,
                this.pos.getX() + 0.5, this.pos.getY() - 0.5, this.pos.getZ() + 0.5, filled);
            this.processingTicks = FILLING_TIME;
            this.sendData();
            return;
        }
        this.processingTicks = -1;
    }

    private boolean canFill(ItemStack stack) {
        return FluidUtil.getFluidHandler(stack.copy()) != null;
    }

    @Nullable
    private IItemHandler getItemsBelow() {
        TileEntity below = this.world.getTileEntity(this.pos.down());
        if (below == null) {
            return null;
        }
        return below.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    /** Fluid goes in from any side but the bottom, which is where it pours out. */
    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return side != EnumFacing.DOWN;
        }
        return super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            && side != EnumFacing.DOWN) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                .cast(this.tank.getCapability());
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("ProcessingTicks", this.processingTicks);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.processingTicks = tag.getInteger("ProcessingTicks");
    }
}

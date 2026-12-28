/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.drain;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

/**
 * Items roll onto the grate from a side, empty over twenty ticks in the middle, and roll off the
 * other side.
 */
public class ItemDrainBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

    public static final int CAPACITY = 1500;

    private static final int EMPTYING_TIME = 20;

    private static final float ROLL_SPEED = 1 / 8.0F;

    private @Nullable TransportedItemStack held;
    private int processingTicks;

    private SmartFluidTankBehaviour tank;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.DRAIN, AllAdvancements.CHAINED_DRAIN);
        behaviours.add(new DirectBeltInputBehaviour(this)
            .allowingBeltFunnels()
            .setInsertionHandler(this::tryInsert));
        this.tank = SmartFluidTankBehaviour.single(this, CAPACITY).forbidInsertion();
        behaviours.add(this.tank);
    }

    public SmartFluidTankBehaviour getTank() {
        return this.tank;
    }

    public @Nullable TransportedItemStack getTransported() {
        return this.held;
    }

    public ItemStack getHeldItem() {
        return this.held == null ? ItemStack.EMPTY : this.held.stack;
    }

    @Nullable
    public FluidStack getRenderedFluid() {
        return this.tank.getPrimaryHandler().getFluid();
    }

    /** @param direction the way the item is travelling */
    private ItemStack tryInsert(TransportedItemStack incoming, EnumFacing direction, boolean simulate) {
        ItemStack stack = incoming.stack;
        if (this.held != null) {
            return stack;
        }
        // One container at a time, so each gets emptied.
        ItemStack rest = ItemStack.EMPTY;
        if (stack.getCount() > 1 && ItemFluids.empty(stack, this.world.rand) != null) {
            rest = ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - 1);
            stack = ItemHandlerHelper.copyStackWithSize(stack, 1);
        }
        if (!simulate) {
            TransportedItemStack transported = incoming.copy();
            transported.stack = stack.copy();
            transported.insertedFrom = direction;
            transported.beltPosition = direction.getAxis().isVertical() ? 0.5F : 0.0F;
            transported.prevBeltPosition = transported.beltPosition;
            transported.locked = false;
            this.hold(transported);
        }
        return rest;
    }

    private void hold(@Nullable TransportedItemStack transported) {
        this.held = transported;
        this.processingTicks = 0;
        this.markDirty();
        this.sendData();
    }

    /** Takes the item off the grate by hand. */
    public ItemStack takeHeldItem() {
        ItemStack stack = this.getHeldItem();
        if (!stack.isEmpty()) {
            this.hold(null);
        }
        return stack;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.held == null) {
            return;
        }

        if (this.processingTicks > 0) {
            this.held.prevBeltPosition = 0.5F;
            this.processingTicks--;
            if (!this.world.isRemote) {
                this.continueEmptying();
            }
            return;
        }

        float previous = this.held.beltPosition;
        this.held.prevBeltPosition = previous;
        this.held.beltPosition = Math.min(1.0F, previous + ROLL_SPEED);
        if (previous < 0.5F && this.held.beltPosition >= 0.5F
            && ItemFluids.empty(this.held.stack, this.world.rand) != null) {
            this.held.beltPosition = 0.5F;
            if (!this.world.isRemote) {
                this.processingTicks = EMPTYING_TIME;
                this.sendData();
            }
            return;
        }
        if (this.held.beltPosition >= 1.0F && !this.world.isRemote) {
            this.rollOff();
        }
    }

    private void continueEmptying() {
        ItemFluids.Emptied emptied = ItemFluids.empty(this.held.stack, this.world.rand);
        if (emptied == null) {
            this.processingTicks = 0;
            this.sendData();
            return;
        }
        this.tank.allowInsertion();
        IFluidHandler handler = this.tank.getPrimaryHandler();
        boolean fits = handler.fill(emptied.fluid().copy(), false) == emptied.fluid().amount;
        if (fits && this.processingTicks == 0) {
            handler.fill(emptied.fluid().copy(), true);
            this.award(AllAdvancements.DRAIN);
        }
        this.tank.forbidInsertion();

        if (!fits) {
            this.processingTicks = EMPTYING_TIME;
        } else if (this.processingTicks == 0) {
            if (emptied.container().isEmpty()) {
                this.held = null;
            } else {
                this.held.stack = emptied.container();
            }
            this.markDirty();
            this.sendData();
        }
    }

    private void rollOff() {
        EnumFacing side = this.held.insertedFrom;
        if (side.getAxis().isVertical()) {
            return;
        }
        BlockPos next = this.pos.offset(side);
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(this.world, next, DirectBeltInputBehaviour.TYPE);
        if (input == null) {
            if (this.world.getBlockState(next).isSideSolid(this.world, next, side.getOpposite())) {
                return;
            }
            EntityItem thrown = new EntityItem(this.world, this.pos.getX() + 0.5D + side.getXOffset() * 0.75D,
                this.pos.getY() + 0.875D, this.pos.getZ() + 0.5D + side.getZOffset() * 0.75D, this.held.stack);
            thrown.motionX = side.getXOffset() * ROLL_SPEED;
            thrown.motionY = 0.125D;
            thrown.motionZ = side.getZOffset() * ROLL_SPEED;
            thrown.setDefaultPickupDelay();
            this.world.spawnEntity(thrown);
            this.hold(null);
            return;
        }
        if (!input.canInsertFromSide(side)) {
            return;
        }
        ItemStack remainder = input.handleInsertion(this.held.copy(), side, false);
        if (remainder.isEmpty()) {
            if (this.world.getTileEntity(next) instanceof ItemDrainBlockEntity) {
                this.award(AllAdvancements.CHAINED_DRAIN);
            }
            this.hold(null);
        } else if (remainder.getCount() != this.held.stack.getCount()) {
            this.held.stack = remainder;
            this.sendData();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (this.held != null) {
            net.minecraft.block.Block.spawnAsEntity(this.world, this.pos, this.held.stack);
            this.held = null;
        }
    }

    /** Items pass through the sides, and fluid leaves by any face but the grate. */
    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return side != null && side.getAxis().isHorizontal();
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return side != EnumFacing.UP;
        }
        return super.hasCapability(capability, side);
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return this.hasCapability(capability, side)
                ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(new SideHandler(side)) : null;
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return this.hasCapability(capability, side)
                ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(this.tank.getCapability()) : null;
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("ProcessingTicks", this.processingTicks);
        if (this.held != null) {
            tag.setTag("HeldItem", this.held.serializeNBT());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.processingTicks = tag.getInteger("ProcessingTicks");
        this.held = tag.hasKey("HeldItem")
            ? TransportedItemStack.read(tag.getCompoundTag("HeldItem")) : null;
    }

    private class SideHandler implements IItemHandler {

        private final EnumFacing side;

        SideHandler(EnumFacing side) {
            this.side = side;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemDrainBlockEntity.this.getHeldItem();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack.isEmpty() ? stack : ItemDrainBlockEntity.this.tryInsert(
                new TransportedItemStack(stack), this.side.getOpposite(), simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = ItemDrainBlockEntity.this.getHeldItem();
            if (stack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack rest = stack.copy();
            ItemStack taken = rest.splitStack(amount);
            if (!simulate) {
                if (rest.isEmpty()) {
                    ItemDrainBlockEntity.this.hold(null);
                } else {
                    ItemDrainBlockEntity.this.held.stack = rest;
                    ItemDrainBlockEntity.this.sendData();
                }
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        return this.containedFluidTooltip(tooltip,
            this.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
    }
}

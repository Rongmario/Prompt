/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.basin;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/**
 * Nine item slots and two fluid tanks in, the same again out. A machine two blocks above reads the
 * contents and runs a recipe over them.
 *
 * <p>Create lets a basin push its results into an adjacent inventory, which needs a wrench to aim
 * and the item movement behaviours Prompt has not ported, so the results stay in the basin for a
 * hand to take. See {@code docs/divergences.md}.
 */
public class BasinBlockEntity extends SmartBlockEntity {

    private static final int TANK_CAPACITY = 1000;

    /** How many lazy ticks pass before the machine above looks again, whatever it was told. */
    private static final int RECIPE_BACKUP_CHECK = 20;

    public final BasinInventory inputInventory = new BasinInventory(9, this);
    public final BasinInventory outputInventory = new BasinInventory(9, this);

    public LerpedFloat ingredientRotation = LerpedFloat.angular();
    public LerpedFloat ingredientRotationSpeed = LerpedFloat.linear();

    private SmartFluidTankBehaviour inputTanks;
    private SmartFluidTankBehaviour outputTanks;

    private CombinedTankWrapper inputFluidTanks;
    private CombinedTankWrapper outputFluidTanks;

    private final BasinItemHandler itemCapability = new BasinItemHandler();
    private final BasinFluidHandler fluidCapability = new BasinFluidHandler();

    /** Set whenever something could make a waiting recipe possible, so the operator re-checks. */
    private boolean contentsChanged = true;

    private int recipeBackupCheck = RECIPE_BACKUP_CHECK;

    public BasinBlockEntity() {
        this.ingredientRotation.startWithValue(0);
        this.ingredientRotationSpeed.startWithValue(0);
        this.inputInventory.whenContentsChanged(slot -> this.notifyChangeOfContents());
        this.outputInventory.forbidInsertion();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.inputTanks = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.INPUT, this, 2,
            TANK_CAPACITY, true).whenFluidUpdates(this::notifyChangeOfContents);
        this.outputTanks = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.OUTPUT, this, 2,
            TANK_CAPACITY, true).whenFluidUpdates(this::notifyChangeOfContents).forbidInsertion();

        behaviours.add(this.inputTanks);
        behaviours.add(this.outputTanks);

        this.inputFluidTanks = wrap(this.inputTanks);
        this.outputFluidTanks = wrap(this.outputTanks);
    }

    private static CombinedTankWrapper wrap(SmartFluidTankBehaviour behaviour) {
        TankSegment[] segments = behaviour.getTanks();
        SmartFluidTank[] tanks = new SmartFluidTank[segments.length];
        for (int index = 0; index < segments.length; index++) {
            tanks[index] = segments[index].getTank();
        }
        return new CombinedTankWrapper(tanks);
    }

    public BasinInventory getInputInventory() {
        return this.inputInventory;
    }

    public BasinInventory getOutputInventory() {
        return this.outputInventory;
    }

    public SmartFluidTankBehaviour getInputTanks() {
        return this.inputTanks;
    }

    public SmartFluidTankBehaviour getOutputTanks() {
        return this.outputTanks;
    }

    public CombinedTankWrapper getInputFluidTanks() {
        return this.inputFluidTanks;
    }

    public boolean isContentsChanged() {
        return this.contentsChanged;
    }

    public void clearContentsChanged() {
        this.contentsChanged = false;
    }

    /**
     * Wakes the machine above. Every path that changes what the basin holds goes through here,
     * which is how a recipe gets picked up without anything searching every tick.
     */
    public void notifyChangeOfContents() {
        this.contentsChanged = true;
        this.markDirty();

        BasinOperatingBlockEntity operator = this.getOperator();
        if (operator != null) {
            operator.scheduleBasinCheck();
        }
    }

    public @Nullable BasinOperatingBlockEntity getOperator() {
        if (this.world == null) {
            return null;
        }
        TileEntity above = this.world.getTileEntity(this.pos.up(2));
        return above instanceof BasinOperatingBlockEntity operator ? operator : null;
    }

    /**
     * Whether everything would fit, and on the real pass, puts it there. Both lists are offered as
     * a whole, so a recipe never half completes.
     */
    public boolean acceptOutputs(List<ItemStack> items, List<FluidStack> fluids, boolean simulate) {
        this.outputInventory.allowInsertion();
        this.outputTanks.allowInsertion();
        try {
            for (ItemStack stack : items) {
                if (!ItemHandlerHelper.insertItemStacked(this.outputInventory, stack.copy(), simulate)
                    .isEmpty()) {
                    return false;
                }
            }
            for (FluidStack stack : fluids) {
                if (this.outputFluidTanks.fill(stack.copy(), !simulate) != stack.amount) {
                    return false;
                }
            }
            return true;
        } finally {
            this.outputInventory.forbidInsertion();
            this.outputTanks.forbidInsertion();
        }
    }

    /**
     * True while the machine above has somewhere to put what it makes. A full basin stalls rather
     * than voiding its results.
     */
    public boolean canContinueProcessing() {
        for (int slot = 0; slot < this.outputInventory.getSlots(); slot++) {
            if (this.outputInventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public float getTotalFluidUnits(float partialTicks) {
        float total = 0;
        for (TankSegment segment : this.inputTanks.getTanks()) {
            total += segment.getTotalUnits(partialTicks);
        }
        for (TankSegment segment : this.outputTanks.getTanks()) {
            total += segment.getTotalUnits(partialTicks);
        }
        return total;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world != null && this.world.isRemote) {
            this.tickIngredientAnimation();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote && this.recipeBackupCheck-- <= 0) {
            this.recipeBackupCheck = RECIPE_BACKUP_CHECK;
            if (!this.isEmpty()) {
                this.notifyChangeOfContents();
            }
        }
    }

    private boolean isEmpty() {
        return this.inputInventory.isEmpty() && this.outputInventory.isEmpty()
            && this.inputTanks.isEmpty() && this.outputTanks.isEmpty();
    }

    /**
     * The items float and turn while a machine is working, and settle when it stops.
     */
    private void tickIngredientAnimation() {
        BasinOperatingBlockEntity operator = this.getOperator();
        boolean running = operator != null && operator.isRunning();
        this.ingredientRotationSpeed.chase(running ? 20.0F : 0.0F, 0.1D, LerpedFloat.Chaser.EXP);
        this.ingredientRotationSpeed.tickChaser();
        this.ingredientRotation.setValue(
            this.ingredientRotation.getValue() + this.ingredientRotationSpeed.getValue());
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setTag("InputItems", this.inputInventory.serializeNBT());
        result.setTag("OutputItems", this.outputInventory.serializeNBT());
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inputInventory.deserializeNBT(tag.getCompoundTag("InputItems"));
        this.outputInventory.deserializeNBT(tag.getCompoundTag("OutputItems"));
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, 1.0D, 0);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.itemCapability);
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(this.fluidCapability);
        }
        return super.getCapability(capability, side);
    }

    /**
     * What the world sees. Items go into the input and come out of the output, never the other way
     * round, so a hopper on top feeds the basin and a hopper below drains the results.
     */
    private class BasinItemHandler implements IItemHandler {

        @Override
        public int getSlots() {
            return BasinBlockEntity.this.inputInventory.getSlots()
                + BasinBlockEntity.this.outputInventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.handlerFor(slot).getStackInSlot(this.indexFor(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return this.isInput(slot)
                ? BasinBlockEntity.this.inputInventory.insertItem(slot, stack, simulate)
                : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return this.isInput(slot)
                ? ItemStack.EMPTY
                : BasinBlockEntity.this.outputInventory.extractItem(this.indexFor(slot), amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.handlerFor(slot).getSlotLimit(this.indexFor(slot));
        }

        private boolean isInput(int slot) {
            return slot < BasinBlockEntity.this.inputInventory.getSlots();
        }

        private BasinInventory handlerFor(int slot) {
            return this.isInput(slot) ? BasinBlockEntity.this.inputInventory
                : BasinBlockEntity.this.outputInventory;
        }

        private int indexFor(int slot) {
            return this.isInput(slot) ? slot : slot - BasinBlockEntity.this.inputInventory.getSlots();
        }
    }

    /**
     * Fluids fill the input tanks and drain from the output tanks, matching the item handler.
     */
    private class BasinFluidHandler implements IFluidHandler {

        @Override
        public IFluidTankProperties[] getTankProperties() {
            IFluidTankProperties[] input = BasinBlockEntity.this.inputFluidTanks.getTankProperties();
            IFluidTankProperties[] output = BasinBlockEntity.this.outputFluidTanks.getTankProperties();
            IFluidTankProperties[] all = new IFluidTankProperties[input.length + output.length];
            System.arraycopy(input, 0, all, 0, input.length);
            System.arraycopy(output, 0, all, input.length, output.length);
            return all;
        }

        @Override
        public int fill(@Nullable FluidStack resource, boolean doFill) {
            return BasinBlockEntity.this.inputFluidTanks.fill(resource, doFill);
        }

        @Override
        public @Nullable FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {
            return BasinBlockEntity.this.outputFluidTanks.drain(resource, doDrain);
        }

        @Override
        public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
            return BasinBlockEntity.this.outputFluidTanks.drain(maxDrain, doDrain);
        }
    }
}

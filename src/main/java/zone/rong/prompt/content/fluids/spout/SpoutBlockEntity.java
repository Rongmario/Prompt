/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.spout;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/**
 * A spout. It pours into the item on the depot or belt two blocks below, by a filling recipe or as
 * into any fluid container.
 *
 * <p>The stream is only a still column. See {@code docs/divergences.md}.
 */
public class SpoutBlockEntity extends SmartBlockEntity {

    public static final int FILLING_TIME = 20;

    public static final int CAPACITY = 1000;

    /** The tick of the countdown at which the item turns. */
    private static final int POUR_TIME = 5;

    private SmartFluidTankBehaviour tank;

    private int processingTicks = -1;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.tank = SmartFluidTankBehaviour.single(this, CAPACITY);
        behaviours.add(this.tank);
        behaviours.add(new BeltProcessingBehaviour(this)
            .whenItemEnters(this::onItemReceived)
            .whileItemHeld(this::whenItemHeld));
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
        if (this.processingTicks >= 0) {
            this.processingTicks--;
        }
    }

    private ProcessingResult onItemReceived(TransportedItemStack transported,
                                            TransportedItemStackHandlerBehaviour handler) {
        if (!canBeFilled(transported.stack)) {
            return ProcessingResult.PASS;
        }
        return this.tank.getPrimaryHandler().isEmpty() || this.getRequiredAmount(transported.stack) > 0
            ? ProcessingResult.HOLD : ProcessingResult.PASS;
    }

    private ProcessingResult whenItemHeld(TransportedItemStack transported,
                                          TransportedItemStackHandlerBehaviour handler) {
        if (this.processingTicks > POUR_TIME) {
            return ProcessingResult.HOLD;
        }
        if (!canBeFilled(transported.stack)) {
            return ProcessingResult.PASS;
        }
        SmartFluidTank tank = this.tank.getPrimaryHandler();
        if (tank.isEmpty()) {
            return ProcessingResult.HOLD;
        }
        int required = this.getRequiredAmount(transported.stack);
        if (required == 0) {
            return ProcessingResult.PASS;
        }
        if (required > tank.getFluidAmount()) {
            return ProcessingResult.HOLD;
        }

        if (this.processingTicks == -1) {
            this.processingTicks = FILLING_TIME;
            this.sendData();
            AllSoundEvents.SPOUTING.playOnServer(this.world, this.pos, 0.75F,
                0.9F + 0.2F * this.world.rand.nextFloat());
        } else if (this.processingTicks == POUR_TIME) {
            handler.processOne(transported, this.fill(transported.stack, required), false);
            this.sendData();
        }
        return ProcessingResult.HOLD;
    }

    private static boolean canBeFilled(ItemStack stack) {
        return ProcessingRecipes.FILLING.find(stack) != null
            || FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(stack, 1)) != null;
    }

    private @Nullable ProcessingRecipe getRecipe(ItemStack stack) {
        FluidStack plenty = new FluidStack(this.getRenderedFluid(), CAPACITY);
        for (ProcessingRecipe recipe : ProcessingRecipes.FILLING.findAll(stack)) {
            if (recipe.getFluidIngredients().get(0).test(plenty)) {
                return recipe;
            }
        }
        return null;
    }

    /** How much of the tank's fluid one of the items takes, or 0 when it takes none. */
    private int getRequiredAmount(ItemStack stack) {
        ProcessingRecipe recipe = this.getRecipe(stack);
        if (recipe != null) {
            return recipe.getFluidIngredients().get(0).amount();
        }
        FluidTank plenty = new FluidTank(new FluidStack(this.getRenderedFluid(), CAPACITY), CAPACITY);
        fillContainer(stack, plenty);
        return CAPACITY - plenty.getFluidAmount();
    }

    private List<ItemStack> fill(ItemStack stack, int amount) {
        SmartFluidTank tank = this.tank.getPrimaryHandler();
        ProcessingRecipe recipe = this.getRecipe(stack);
        if (recipe == null) {
            return List.of(fillContainer(stack, tank));
        }
        tank.drain(amount, true);
        return recipe.rollResults(this.world.rand);
    }

    /** Pours into one of the items. Empty when it takes none of the fluid. */
    public static ItemStack fillContainer(ItemStack stack, IFluidHandler source) {
        ItemStack container = ItemHandlerHelper.copyStackWithSize(stack, 1);
        FluidActionResult filled = FluidBucketItem.tryFill(container, source);
        return filled.isSuccess() ? filled.getResult()
            : FluidUtil.tryFillContainer(container, source, CAPACITY, null, true).getResult();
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

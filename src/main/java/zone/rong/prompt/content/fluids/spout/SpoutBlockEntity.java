/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.spout;

import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.client.FluidParticle;
import zone.rong.prompt.foundation.advancement.AdvancementBehaviour;
import zone.rong.prompt.AllItems;
import net.minecraft.item.Item;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.infrastructure.config.RecipesConfig;
import net.minecraft.util.ResourceLocation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraftforge.fluids.FluidRegistry;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockCauldron;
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
 * <p>The stream is only a still column.
 */
public class SpoutBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

    public static final int FILLING_TIME = 20;

    public static final int CAPACITY = 1000;

    /** The tick of the countdown at which the item turns. */
    private static final int POUR_TIME = 5;

    private SmartFluidTankBehaviour tank;

    private static final int FARMLAND_STEP = 100;

    private static final int CAULDRON_LEVEL = 250;

    /** Tinkers' casting table and basin share a block. */
    private static final ResourceLocation CASTING = new ResourceLocation("tconstruct", "casting");

    private int processingTicks = -1;

    private boolean pouringOntoBlock;

    /** The fluid of a pour the clients have yet to hear of. */
    private @Nullable FluidStack splash;

    /** The three treats one spout has made, for whoever placed it. */
    private boolean filledBerries;

    private boolean filledApple;

    private boolean filledRoll;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.SPOUT, AllAdvancements.FOODS);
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
            FluidStack pouring = this.getRenderedFluid();
            if (this.processingTicks >= 8 && pouring != null) {
                FluidParticle.spawn(this.world, pouring, VecHelper.getCenterOf(this.pos).subtract(0, 0.5D, 0),
                    new Vec3d(0, -0.1D, 0));
            }
            return;
        }
        if (this.processingTicks >= 0) {
            this.processingTicks--;
        }
        this.tickBlockPouring();
    }

    private ProcessingResult onItemReceived(TransportedItemStack transported,
                                            TransportedItemStackHandlerBehaviour handler) {
        if (!ItemFluids.canFill(transported.stack)) {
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
        if (!ItemFluids.canFill(transported.stack)) {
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
            this.splash = tank.getFluid().copy();
            handler.processOne(transported, this.fill(transported.stack), false);
            this.sendData();
        }
        return ProcessingResult.HOLD;
    }

    /** How much of the tank's fluid one of the items takes, or 0 when it takes none. */
    private int getRequiredAmount(ItemStack stack) {
        FluidStack fluid = this.getRenderedFluid();
        return fluid == null ? 0 : ItemFluids.requiredAmount(stack, fluid, this.world.rand);
    }

    private List<ItemStack> fill(ItemStack stack) {
        ItemStack filled = ItemFluids.fill(stack, this.tank.getPrimaryHandler(), this.world.rand);
        if (!filled.isEmpty()) {
            this.awardFilling(filled.getItem());
        }
        return filled.isEmpty() ? List.of() : List.of(filled);
    }

    private void awardFilling(Item made) {
        this.award(AllAdvancements.SPOUT);
        AdvancementBehaviour advancements = this.getBehaviour(AdvancementBehaviour.TYPE);
        if (advancements == null || !advancements.isOwnerPresent()) {
            return;
        }
        this.filledBerries |= made == AllItems.CHOCOLATE_GLAZED_BERRIES.get();
        this.filledApple |= made == AllItems.HONEYED_APPLE.get();
        this.filledRoll |= made == AllItems.SWEET_ROLL.get();
        if (this.filledBerries && this.filledApple && this.filledRoll) {
            this.award(AllAdvancements.FOODS);
        }
        this.markDirty();
    }

    /**
     * Water wets farmland a step of moisture at a time, and raises a cauldron a level at a time.
     * Any fluid a casting table takes goes into it.
     *
     * @return what one step costs, or 0 when the block takes nothing
     */
    private int pourOntoBlock(boolean simulate) {
        FluidStack fluid = this.getRenderedFluid();
        if (fluid == null) {
            return 0;
        }
        BlockPos target = this.pos.down(2);
        IBlockState state = this.world.getBlockState(target);
        if (RecipesConfig.ALLOW_CASTING_BY_SPOUT && CASTING.equals(state.getBlock().getRegistryName())) {
            return this.cast(target, fluid, simulate);
        }
        if (fluid.getFluid() != FluidRegistry.WATER) {
            return 0;
        }
        if (state.getBlock() == Blocks.FARMLAND && state.getValue(BlockFarmland.MOISTURE) < 7) {
            if (!simulate) {
                this.world.setBlockState(target, state.cycleProperty(BlockFarmland.MOISTURE), 2);
            }
            return FARMLAND_STEP;
        }
        if (state.getBlock() == Blocks.CAULDRON && state.getValue(BlockCauldron.LEVEL) < 3) {
            if (!simulate) {
                Blocks.CAULDRON.setWaterLevel(this.world, target, state, state.getValue(BlockCauldron.LEVEL) + 1);
            }
            return CAULDRON_LEVEL;
        }
        return 0;
    }

    private int cast(BlockPos target, FluidStack fluid, boolean simulate) {
        TileEntity table = this.world.getTileEntity(target);
        IFluidHandler handler = table == null ? null
            : table.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        if (handler == null || handler.getTankProperties().length != 1) {
            return 0;
        }
        FluidStack contained = handler.getTankProperties()[0].getContents();
        if (contained != null && !contained.isFluidEqual(fluid)) {
            return 0;
        }
        // Less than a bucket waits for more, so long as the table has room for more than that.
        if (fluid.amount < 1000
            && handler.fill(new FluidStack(fluid, fluid.amount + 1), false) > fluid.amount) {
            return 0;
        }
        return handler.fill(fluid.copy(), !simulate);
    }

    private void tickBlockPouring() {
        if (this.processingTicks == -1) {
            int cost = this.pourOntoBlock(true);
            if (cost > 0 && this.tank.getPrimaryHandler().getFluidAmount() >= cost) {
                this.processingTicks = FILLING_TIME;
                this.pouringOntoBlock = true;
                this.sendData();
            }
        } else if (this.pouringOntoBlock && this.processingTicks == POUR_TIME) {
            int cost = this.pourOntoBlock(true);
            if (cost > 0 && this.tank.getPrimaryHandler().getFluidAmount() >= cost) {
                this.splash = this.getRenderedFluid().copy();
                this.pourOntoBlock(false);
                this.tank.getPrimaryHandler().drain(cost, true);
                this.sendData();
                AllSoundEvents.SPOUTING.playOnServer(this.world, this.pos, 0.75F,
                    0.9F + 0.2F * this.world.rand.nextFloat());
            }
            this.pouringOntoBlock = false;
        }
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
        tag.setBoolean("FilledBerries", this.filledBerries);
        tag.setBoolean("FilledApple", this.filledApple);
        tag.setBoolean("FilledRoll", this.filledRoll);
        tag.setInteger("ProcessingTicks", this.processingTicks);
        if (clientPacket && this.splash != null) {
            tag.setTag("Splash", this.splash.writeToNBT(new NBTTagCompound()));
            this.splash = null;
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.filledBerries = tag.getBoolean("FilledBerries");
        this.filledApple = tag.getBoolean("FilledApple");
        this.filledRoll = tag.getBoolean("FilledRoll");
        super.read(tag, clientPacket);
        this.processingTicks = tag.getInteger("ProcessingTicks");
        if (clientPacket && this.world != null && tag.hasKey("Splash")) {
            FluidStack splashed = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("Splash"));
            if (splashed != null) {
                FluidParticle.spoutSplash(this.world, this.pos, splashed);
            }
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        return this.containedFluidTooltip(tooltip,
            this.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
    }
}

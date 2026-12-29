/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.client.BasinFluidParticle;
import zone.rong.prompt.client.FluidParticle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.util.Constants;
import net.minecraft.nbt.NBTBase;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;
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
 * <p>A basin turned to one side pours its results into whatever sits one block down on that side.
 */
public class BasinBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

    private static final int TANK_CAPACITY = 1000;

    /** How many lazy ticks pass before the machine above looks again, whatever it was told. */
    private static final int RECIPE_BACKUP_CHECK = 20;

    public final BasinInventory inputInventory = new BasinInventory(9, this);
    public final BasinInventory outputInventory = new BasinInventory(9, this);

    private final List<ItemStack> spoutItems = new ArrayList<>();
    private final List<FluidStack> spoutFluids = new ArrayList<>();

    /** How many ticks a fluid or item shows leaving the spout. */
    public static final int LEAVING_TIME = 10;

    /** What just left the spout, on its way to the clients. */
    private final List<FluidStack> poured = new ArrayList<>();
    private final List<ItemStack> dropped = new ArrayList<>();

    /** Client only. Each item seen leaving the spout, and the ticks it has left to show. */
    private final Map<ItemStack, Integer> leaving = new LinkedHashMap<>();

    /** Client only. Each fluid seen leaving the spout, and the ticks it has left to show. */
    private final Map<FluidStack, Integer> pouring = new LinkedHashMap<>();
    private final Set<EnumFacing> disabledSpouts = EnumSet.noneOf(EnumFacing.class);
    private @Nullable EnumFacing preferredSpout;

    private FilteringBehaviour filtering;

    public LerpedFloat ingredientRotation = LerpedFloat.angular();
    public LerpedFloat ingredientRotationSpeed = LerpedFloat.linear();

    private SmartFluidTankBehaviour inputTanks;
    private SmartFluidTankBehaviour outputTanks;

    private CombinedTankWrapper inputFluidTanks;
    private CombinedTankWrapper recipeFluidTanks;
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
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.basin()).forRecipes()
            .withCallback(filter -> this.notifyChangeOfContents()));
        behaviours.add(new DirectBeltInputBehaviour(this));

        this.inputFluidTanks = wrap(this.inputTanks);
        // A recipe may use what an earlier one left in the output tanks.
        this.recipeFluidTanks = wrap(this.outputTanks, this.inputTanks);
        this.outputFluidTanks = wrap(this.outputTanks);
    }

    private static CombinedTankWrapper wrap(SmartFluidTankBehaviour... behaviours) {
        return new CombinedTankWrapper(Arrays.stream(behaviours)
            .flatMap(behaviour -> Arrays.stream(behaviour.getTanks()))
            .map(TankSegment::getTank)
            .toArray(SmartFluidTank[]::new));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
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

    public CombinedTankWrapper getRecipeFluidTanks() {
        return this.recipeFluidTanks;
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
     * Whether everything would fit, and on the real pass, takes it. Both lists are offered as a
     * whole, so a recipe never half completes. A basin turned to one side only asks that something
     * there can receive, and holds the results until it does.
     */
    public boolean acceptOutputs(List<ItemStack> items, List<FluidStack> fluids, boolean simulate) {
        EnumFacing facing = this.getBlockState().getValue(BasinBlock.FACING);
        if (facing != EnumFacing.DOWN) {
            BlockPos target = this.pos.down().offset(facing);
            if (!items.isEmpty() && !this.takesItems(target, facing)) {
                return false;
            }
            boolean tankThere = this.fluidTarget(target, facing) != null;
            if (!tankThere && !this.fillOutputTanks(fluids, simulate)) {
                return false;
            }
            if (!simulate) {
                items.forEach(stack -> this.spoutItems.add(stack.copy()));
                if (tankThere) {
                    fluids.forEach(stack -> this.spoutFluids.add(stack.copy()));
                }
                this.pourSpout();
                this.markDirty();
            }
            return true;
        }

        this.outputInventory.allowInsertion();
        try {
            for (ItemStack stack : items) {
                if (!ItemHandlerHelper.insertItemStacked(this.outputInventory, stack.copy(), simulate)
                    .isEmpty()) {
                    return false;
                }
            }
        } finally {
            this.outputInventory.forbidInsertion();
        }
        return this.fillOutputTanks(fluids, simulate);
    }

    private boolean fillOutputTanks(List<FluidStack> fluids, boolean simulate) {
        this.outputTanks.allowInsertion();
        try {
            for (FluidStack stack : fluids) {
                if (this.outputFluidTanks.fill(stack.copy(), !simulate) != stack.amount) {
                    return false;
                }
            }
            return true;
        } finally {
            this.outputTanks.forbidInsertion();
        }
    }

    private boolean takesItems(BlockPos target, EnumFacing facing) {
        return BlockEntityBehaviour.get(this.world, target, DirectBeltInputBehaviour.TYPE) != null
            || this.itemTarget(target, facing) != null;
    }

    private @Nullable IItemHandler itemTarget(BlockPos target, EnumFacing facing) {
        TileEntity blockEntity = this.world.getTileEntity(target);
        return blockEntity == null ? null : blockEntity.getCapability(
            CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, facing.getOpposite());
    }

    private @Nullable IFluidHandler fluidTarget(BlockPos target, EnumFacing facing) {
        TileEntity blockEntity = this.world.getTileEntity(target);
        return blockEntity == null ? null : blockEntity.getCapability(
            CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, facing.getOpposite());
    }

    private ItemStack pourItem(ItemStack stack, BlockPos target, EnumFacing facing) {
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(this.world, target, DirectBeltInputBehaviour.TYPE);
        if (input != null) {
            return input.canInsertFromSide(facing) ? input.handleInsertion(stack.copy(), facing, false) : stack;
        }
        IItemHandler handler = this.itemTarget(target, facing);
        return handler == null ? stack : ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
    }

    /** Moves what waits under the spout on. A basin turned back down drops it instead. */
    private void pourSpout() {
        EnumFacing facing = this.getBlockState().getValue(BasinBlock.FACING);
        if (facing == EnumFacing.DOWN) {
            this.spoutItems.forEach(stack -> Block.spawnAsEntity(this.world, this.pos, stack));
            this.spoutItems.clear();
            this.spoutFluids.clear();
            this.notifyChangeOfContents();
            return;
        }

        BlockPos target = this.pos.down().offset(facing);
        boolean moved = false;
        for (int index = 0; index < this.spoutItems.size(); index++) {
            ItemStack stack = this.spoutItems.get(index);
            ItemStack left = this.pourItem(stack, target, facing);
            moved |= left.getCount() != stack.getCount();
            if (left.getCount() != stack.getCount()) {
                ItemStack gone = stack.copy();
                gone.shrink(left.getCount());
                this.dropped.add(gone);
            }
            this.spoutItems.set(index, left);
        }
        this.spoutItems.removeIf(ItemStack::isEmpty);

        IFluidHandler tank = this.fluidTarget(target, facing);
        if (tank != null) {
            for (Iterator<FluidStack> iterator = this.spoutFluids.iterator(); iterator.hasNext();) {
                FluidStack fluid = iterator.next();
                if (tank.fill(fluid.copy(), false) == fluid.amount) {
                    tank.fill(fluid.copy(), true);
                    iterator.remove();
                    this.poured.add(fluid);
                    moved = true;
                }
            }
        }
        if (moved) {
            this.notifyChangeOfContents();
        }
        if (!this.poured.isEmpty() || !this.dropped.isEmpty()) {
            this.sendData();
        }
    }

    /**
     * A click with the wrench aims the spout at that side. A second click on the side it already
     * faces closes that side.
     */
    public void onWrenched(EnumFacing face) {
        this.disabledSpouts.remove(face);
        if (this.getBlockState().getValue(BasinBlock.FACING) == face) {
            if (this.preferredSpout == face) {
                this.preferredSpout = null;
            }
            this.disabledSpouts.add(face);
        } else {
            this.preferredSpout = face;
        }
        this.updateSpout();
        this.markDirty();
    }

    public void updateSpout() {
        EnumFacing facing = EnumFacing.DOWN;
        if (this.preferredSpout != null && this.canSpoutTo(this.preferredSpout)) {
            facing = this.preferredSpout;
        } else {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                if (!this.disabledSpouts.contains(side) && this.canSpoutTo(side)) {
                    facing = side;
                    break;
                }
            }
        }
        IBlockState state = this.getBlockState();
        if (state.getValue(BasinBlock.FACING) != facing) {
            this.world.setBlockState(this.pos, state.withProperty(BasinBlock.FACING, facing), 2);
            this.notifyChangeOfContents();
        }
    }

    private boolean canSpoutTo(EnumFacing side) {
        if (side.getAxis().isVertical()) {
            return false;
        }
        BlockPos beside = this.pos.offset(side);
        BlockPos below = beside.down();
        IBlockState state = this.world.getBlockState(beside);
        if (AbstractFunnelBlock.isFunnel(state)) {
            if (side == AbstractFunnelBlock.getFunnelFacing(state)) {
                return false;
            }
        } else if (state.getCollisionBoundingBox(this.world, beside) != Block.NULL_AABB) {
            return false;
        } else if (this.world.getTileEntity(below) instanceof BeltBlockEntity belt) {
            return belt.getSpeed() == 0 || belt.getMovementFacing() != side.getOpposite();
        }
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(this.world, below, DirectBeltInputBehaviour.TYPE);
        return input != null && input.canInsertFromSide(side);
    }

    /** A basin whose spout is backed up stalls rather than piling up more. */
    public boolean canContinueProcessing() {
        return this.spoutItems.isEmpty() && this.spoutFluids.isEmpty();
    }

    public void dropContents() {
        ItemHelper.dropContents(this.world, this.pos, this.inputInventory);
        ItemHelper.dropContents(this.world, this.pos, this.outputInventory);
        this.spoutItems.forEach(stack -> Block.spawnAsEntity(this.world, this.pos, stack));
        this.spoutItems.clear();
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
            this.spawnFluidParticles();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        this.updateSpout();
        if (!this.spoutItems.isEmpty() || !this.spoutFluids.isEmpty()) {
            this.pourSpout();
        }
        if (this.recipeBackupCheck-- <= 0) {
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

    /** Client only. */
    public Map<ItemStack, Integer> getLeavingItems() {
        return this.leaving;
    }

    /** Blots on the surface where the basin holds two fluids, and drops from the spout. */
    private void spawnFluidParticles() {
        EnumFacing facing = this.getBlockState().getValue(BasinBlock.FACING);
        if (facing != EnumFacing.DOWN) {
            Vec3d direction = new Vec3d(facing.getDirectionVec());
            Vec3d lip = VecHelper.getCenterOf(this.pos).add(direction.scale(0.65D)).subtract(0, 0.25D, 0);
            Vec3d motion = direction.scale(1 / 16.0D).subtract(0, 1 / 16.0D, 0);
            this.pouring.keySet().forEach(fluid -> {
                for (int i = 0; i < 2; i++) {
                    FluidParticle.spawn(this.world, fluid, lip,
                        VecHelper.offsetRandomly(motion, this.world.rand, 1 / 16.0F));
                }
            });
        }
        this.pouring.entrySet().removeIf(entry -> entry.setValue(entry.getValue() - 1) <= 1);
        this.leaving.entrySet().removeIf(entry -> entry.setValue(entry.getValue() - 1) <= 1);

        boolean stirred = this.getOperator() instanceof MechanicalMixerBlockEntity mixer && mixer.running
            && mixer.runningTicks <= 20;
        if (!stirred && this.world.rand.nextInt(8) != 0) {
            return;
        }
        List<FluidStack> held = new ArrayList<>();
        for (SmartFluidTankBehaviour tanks : new SmartFluidTankBehaviour[] { this.inputTanks, this.outputTanks }) {
            tanks.forEach(segment -> {
                FluidStack fluid = segment.getTank().getFluid();
                if (fluid != null && fluid.amount > 0) {
                    held.add(fluid);
                }
            });
        }
        if (held.size() < 2) {
            return;
        }
        float surface = this.pos.getY() + 2 / 16.0F + 1 / 32.0F
            + 12 / 16.0F * MathHelper.clamp(this.getTotalFluidUnits(0) / 2000, 0, 1);
        for (int i = 0; i < held.size(); i++) {
            if (stirred) {
                float angle = 360.0F / held.size() * (1 + i) + AnimationTickHolder.getTicks() * 18 % 360;
                Vec3d offset = VecHelper.rotate(new Vec3d(1 / 16.0D, 0, 0), angle, EnumFacing.Axis.Y);
                BasinFluidParticle.spawn(this.world, held.get(i),
                    new Vec3d(this.pos.getX() + 0.5D + offset.x, surface, this.pos.getZ() + 0.5D + offset.z), true);
            } else {
                BasinFluidParticle.spawn(this.world, held.get(i), new Vec3d(
                    this.pos.getX() + 2 / 16.0D + 12 / 16.0D * this.world.rand.nextFloat(), surface,
                    this.pos.getZ() + 2 / 16.0D + 12 / 16.0D * this.world.rand.nextFloat()), false);
            }
        }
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
        NBTTagList items = new NBTTagList();
        this.spoutItems.forEach(stack -> items.appendTag(stack.serializeNBT()));
        result.setTag("SpoutItems", items);
        NBTTagList fluids = new NBTTagList();
        this.spoutFluids.forEach(stack -> fluids.appendTag(stack.writeToNBT(new NBTTagCompound())));
        result.setTag("SpoutFluids", fluids);
        if (clientPacket && !this.poured.isEmpty()) {
            NBTTagList out = new NBTTagList();
            this.poured.forEach(stack -> out.appendTag(stack.writeToNBT(new NBTTagCompound())));
            result.setTag("Poured", out);
            this.poured.clear();
        }
        if (clientPacket && !this.dropped.isEmpty()) {
            NBTTagList out = new NBTTagList();
            this.dropped.forEach(stack -> out.appendTag(stack.serializeNBT()));
            result.setTag("Dropped", out);
            this.dropped.clear();
        }
        if (this.preferredSpout != null) {
            result.setInteger("PreferredSpout", this.preferredSpout.getIndex());
        }
        result.setIntArray("DisabledSpouts",
            this.disabledSpouts.stream().mapToInt(EnumFacing::getIndex).toArray());
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket) {
            for (NBTBase entry : tag.getTagList("Poured", Constants.NBT.TAG_COMPOUND)) {
                FluidStack fluid = FluidStack.loadFluidStackFromNBT((NBTTagCompound) entry);
                if (fluid != null && this.pouring.size() < 3) {
                    this.pouring.put(fluid, LEAVING_TIME);
                }
            }
            for (NBTBase entry : tag.getTagList("Dropped", Constants.NBT.TAG_COMPOUND)) {
                if (this.leaving.size() < 3) {
                    this.leaving.put(new ItemStack((NBTTagCompound) entry), LEAVING_TIME);
                }
            }
        }
        this.inputInventory.deserializeNBT(tag.getCompoundTag("InputItems"));
        this.outputInventory.deserializeNBT(tag.getCompoundTag("OutputItems"));
        this.spoutItems.clear();
        NBTTagList items = tag.getTagList("SpoutItems", 10);
        for (int index = 0; index < items.tagCount(); index++) {
            this.spoutItems.add(new ItemStack(items.getCompoundTagAt(index)));
        }
        this.spoutFluids.clear();
        NBTTagList fluids = tag.getTagList("SpoutFluids", 10);
        for (int index = 0; index < fluids.tagCount(); index++) {
            this.spoutFluids.add(FluidStack.loadFluidStackFromNBT(fluids.getCompoundTagAt(index)));
        }
        this.preferredSpout = tag.hasKey("PreferredSpout")
            ? EnumFacing.byIndex(tag.getInteger("PreferredSpout")) : null;
        this.disabledSpouts.clear();
        for (int side : tag.getIntArray("DisabledSpouts")) {
            this.disabledSpouts.add(EnumFacing.byIndex(side));
        }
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
     * What the world sees. Items only go into the input. Both halves give items back.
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
            return this.handlerFor(slot).extractItem(this.indexFor(slot), amount, simulate);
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
     * Fluids only fill the input tanks. Draining takes results first, then ingredients.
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
            FluidStack drained = BasinBlockEntity.this.outputFluidTanks.drain(resource, doDrain);
            return drained != null ? drained : BasinBlockEntity.this.inputFluidTanks.drain(resource, doDrain);
        }

        @Override
        public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
            FluidStack drained = BasinBlockEntity.this.outputFluidTanks.drain(maxDrain, doDrain);
            return drained != null ? drained : BasinBlockEntity.this.inputFluidTanks.drain(maxDrain, doDrain);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        int header = tooltip.size();
        PromptLang.translate("gui.goggles.basin_contents").forGoggles(tooltip);

        IItemHandler items = this.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                PromptLang.builder()
                    .text(TextFormatting.GRAY, stack.getDisplayName())
                    .text(TextFormatting.GREEN, " x" + stack.getCount())
                    .forGoggles(tooltip, 1);
            }
        }

        LangBuilder unit = PromptLang.translate("generic.unit.millibuckets");
        IFluidHandler fluids =
            this.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        for (IFluidTankProperties tank : fluids.getTankProperties()) {
            FluidStack fluid = tank.getContents();
            if (fluid != null && fluid.amount > 0) {
                PromptLang.fluidName(fluid)
                    .style(TextFormatting.GRAY)
                    .space()
                    .add(PromptLang.number(fluid.amount).add(unit).style(TextFormatting.BLUE))
                    .forGoggles(tooltip, 1);
            }
        }

        // A heading over nothing is left off.
        if (tooltip.size() == header + 1) {
            tooltip.remove(header);
        }
        return true;
    }
}

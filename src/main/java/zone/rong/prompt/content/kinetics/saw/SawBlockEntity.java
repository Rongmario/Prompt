/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.saw;

import net.minecraft.block.SoundType;
import zone.rong.prompt.AllSoundEvents;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockReed;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.kinetics.base.BlockBreakingKineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.processing.recipe.ProcessingInventory;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * An item slides across the blade while its countdown runs, the recipe applies just before the
 * middle, and the results slide off the far side.
 *
 * <p>Results go to a belt, depot or funnel in the direction of travel, and are thrown where
 * there is none.
 */
public class SawBlockEntity extends BlockBreakingKineticBlockEntity {

    public final ProcessingInventory inventory = new ProcessingInventory(this::start);

    /** Cycles so an item with several cutting recipes gives a different one each pass. */
    private int recipeIndex;

    private FilteringBehaviour filtering;

    /** Which way round a vertical saw faces. Block metadata has no room for it. */
    private boolean flipped;

    /** What the blade has just cut, for the clients to hear. */
    private ItemStack playEvent = ItemStack.EMPTY;

    public SawBlockEntity() {
        this.inventory.remainingTime = -1;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.SAW_PROCESSING);
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.saw()).forRecipes());
        behaviours.add(new DirectBeltInputBehaviour(this).onlyInsertWhen(side -> this.canProcess()));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    public boolean isFlipped() {
        return this.flipped;
    }

    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
        this.markDirty();
        this.sendData();
    }

    /** The recipes whose first result the filter lets through. */
    private List<ProcessingRecipe> getRecipes(ItemStack input) {
        List<ProcessingRecipe> recipes = ProcessingRecipes.CUTTING.findAll(input);
        recipes.removeIf(recipe -> recipe.getResults().isEmpty()
            || !this.filtering.test(recipe.getResults().get(0).stack()));
        return recipes;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(0.125D);
    }

    @Override
    public void tick() {
        if (this.shouldRun() && this.ticksUntilNextProgress < 0) {
            this.destroyNextTick();
        }
        super.tick();

        if (!this.canProcess() || this.getSpeed() == 0 || this.world == null) {
            return;
        }

        if (this.inventory.remainingTime == -1) {
            if (!this.inventory.isEmpty() && !this.inventory.appliedRecipe) {
                this.start(this.inventory.getStackInSlot(0));
            }
            return;
        }

        float processingSpeed = MathHelper.clamp(Math.abs(this.getSpeed()) / 24.0F, 1.0F, 128.0F);
        this.inventory.remainingTime -= processingSpeed;

        if (this.inventory.remainingTime > 0) {
            this.spawnParticles(this.inventory.getStackInSlot(0));
        }

        // The recipe applies just before the item reaches the blade, then it rides back out.
        if (this.inventory.remainingTime < 5 && !this.inventory.appliedRecipe) {
            if (this.world.isRemote) {
                return;
            }
            this.playEvent = this.inventory.getStackInSlot(0).copy();
            this.applyRecipe();
            this.inventory.appliedRecipe = true;
            this.inventory.recipeDuration = 20;
            this.inventory.remainingTime = 20;
            this.sendData();
            return;
        }

        if (this.inventory.remainingTime > 0) {
            return;
        }
        this.inventory.remainingTime = 0;

        if (this.world.isRemote) {
            return;
        }
        this.ejectResults();
    }

    private void ejectResults() {
        Vec3d movement = this.getItemMovementVec();
        EnumFacing direction = EnumFacing.getFacingFromVector((float) movement.x, 0, (float) movement.z);
        DirectBeltInputBehaviour next = BlockEntityBehaviour.get(this.world, this.pos.offset(direction),
            DirectBeltInputBehaviour.TYPE);
        if (next != null) {
            this.handOver(next, direction);
            return;
        }
        Vec3d outPos = new Vec3d(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D)
            .add(movement.scale(0.5D))
            .add(0, 0.5D, 0);
        Vec3d outMotion = movement.scale(0.0625D).add(0, 0.125D, 0);

        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            EntityItem entity = new EntityItem(this.world, outPos.x, outPos.y, outPos.z, stack);
            entity.motionX = outMotion.x;
            entity.motionY = outMotion.y;
            entity.motionZ = outMotion.z;
            entity.setDefaultPickupDelay();
            this.world.spawnEntity(entity);
        }

        this.inventory.clear();
        this.inventory.remainingTime = -1;
        this.sendData();
    }

    /** What does not fit stays on the saw and is tried again next tick. */
    private void handOver(DirectBeltInputBehaviour next, EnumFacing direction) {
        if (!next.canInsertFromSide(direction)) {
            return;
        }
        boolean changed = false;
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remainder = next.handleInsertion(stack, direction, false);
            if (remainder.getCount() != stack.getCount()) {
                this.inventory.setStackInSlot(slot, remainder);
                changed = true;
            }
        }
        if (this.inventory.isEmpty()) {
            this.inventory.clear();
            this.inventory.remainingTime = -1;
        }
        if (changed) {
            this.markDirty();
            this.sendData();
        }
    }

    /**
     * Along the saw's rotation axis, reversed when it turns the other way.
     */
    public Vec3d getItemMovementVec() {
        boolean alongX = !this.getBlockState().getValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE);
        int sign = this.getSpeed() < 0 ? -1 : 1;
        return new Vec3d(alongX ? sign : 0, 0, alongX ? 0 : -sign);
    }

    public void insertItem(EntityItem entity) {
        if (!this.canProcess() || !this.inventory.isEmpty() || !entity.isEntityAlive()
            || this.world.isRemote) {
            return;
        }

        ItemStack remainder = this.inventory.insertItem(0, entity.getItem().copy(), false);
        if (remainder.isEmpty()) {
            entity.setDead();
        } else {
            entity.setItem(remainder);
        }
    }

    /**
     * Called when something lands in slot zero. Picks the next recipe and sets the countdown; a
     * missing recipe still costs ten ticks so the item is not retried every tick.
     */
    public void start(ItemStack inserted) {
        if (!this.canProcess() || this.inventory.isEmpty() || this.world.isRemote) {
            return;
        }

        List<ProcessingRecipe> recipes = this.getRecipes(inserted);
        if (recipes.isEmpty()) {
            this.inventory.remainingTime = this.inventory.recipeDuration = 10;
            this.inventory.appliedRecipe = false;
            this.sendData();
            return;
        }

        this.recipeIndex = (this.recipeIndex + 1) % recipes.size();
        int time = recipes.get(this.recipeIndex).getProcessingDuration();

        this.inventory.remainingTime = time * Math.max(1, inserted.getCount() / 5);
        this.inventory.recipeDuration = this.inventory.remainingTime;
        this.inventory.appliedRecipe = false;
        this.sendData();
    }

    private void applyRecipe() {
        ItemStack input = this.inventory.getStackInSlot(0);
        List<ProcessingRecipe> recipes = this.getRecipes(input);
        if (recipes.isEmpty()) {
            return;
        }
        if (this.recipeIndex >= recipes.size()) {
            this.recipeIndex = 0;
        }

        ProcessingRecipe recipe = recipes.get(this.recipeIndex);
        int rolls = input.getCount();
        List<ItemStack> results = new ArrayList<>();
        this.inventory.clear();

        for (int roll = 0; roll < rolls; roll++) {
            for (ItemStack result : recipe.rollResults(this.world.rand)) {
                ItemHelper.addToList(result, results);
            }
        }

        for (int slot = 0; slot < results.size() && slot + 1 < this.inventory.getSlots(); slot++) {
            this.inventory.setStackInSlot(slot + 1, results.get(slot));
        }
        this.award(AllAdvancements.SAW_PROCESSING);
    }

    private void spawnParticles(ItemStack stack) {
        if (stack.isEmpty() || !this.world.isRemote) {
            return;
        }

        Vec3d movement = this.getItemMovementVec();
        float offset = this.inventory.recipeDuration != 0
            ? this.inventory.remainingTime / this.inventory.recipeDuration : 0;
        offset /= 2;
        if (this.inventory.appliedRecipe) {
            offset -= 0.5F;
        }

        boolean block = stack.getItem() instanceof ItemBlock;
        float speed = block ? 1.0F : 0.125F;
        this.world.spawnParticle(block ? EnumParticleTypes.BLOCK_CRACK : EnumParticleTypes.ITEM_CRACK,
            this.pos.getX() + 0.5D - movement.x * offset,
            this.pos.getY() + 0.45D,
            this.pos.getZ() + 0.5D - movement.z * offset,
            -movement.x * speed, this.world.rand.nextFloat() * speed, -movement.z * speed,
            block ? Item.getIdFromItem(stack.getItem()) + (stack.getMetadata() << 12)
                : Item.getIdFromItem(stack.getItem()),
            block ? 0 : stack.getMetadata());
    }

    private boolean canProcess() {
        return this.getBlockState().getValue(SawBlock.FACING) == EnumFacing.UP;
    }

    @Override
    protected boolean shouldRun() {
        return SawBlock.isHorizontal(this.getBlockState());
    }

    @Override
    protected BlockPos getBreakingPos() {
        return this.pos.offset(this.getBlockState().getValue(SawBlock.FACING));
    }

    @Override
    public boolean canBreak(IBlockState stateToBreak, float hardness) {
        return super.canBreak(stateToBreak, hardness)
            && isSawable(this.world, this.breakingPos, stateToBreak);
    }

    /** Wood, leaves and the plants a saw harvests. Flowers, grass and saplings stay. */
    public static boolean isSawable(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockSapling) {
            return false;
        }
        return TreeCutter.isLog(world, pos) || block.isLeaves(state, world, pos) || TreeCutter.isChorus(state)
            || block instanceof BlockCactus || block instanceof BlockReed || state.getMaterial() == Material.GOURD;
    }

    @Override
    public void onBlockBroken(IBlockState stateToBreak) {
        super.onBlockBroken(stateToBreak);
        BlockPos cut = this.breakingPos;
        TreeCutter.fell(this.world, cut, stateToBreak, (pos, stack) -> {
            float distance = (float) Math.sqrt(pos.distanceSq(cut));
            EntityItem entity = new EntityItem(this.world, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, stack);
            // It topples away from the saw, faster the higher it was.
            entity.motionX = (cut.getX() - this.pos.getX()) * distance / 20.0F;
            entity.motionY = (cut.getY() - this.pos.getY()) * distance / 20.0F;
            entity.motionZ = (cut.getZ() - this.pos.getZ()) * distance / 20.0F;
            this.world.spawnEntity(entity);
        });
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inventory);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setTag("Inventory", this.inventory.serializeNBT());
        result.setInteger("RecipeIndex", this.recipeIndex);
        result.setBoolean("Flipped", this.flipped);
        if (clientPacket && !this.playEvent.isEmpty()) {
            result.setTag("PlayEvent", this.playEvent.serializeNBT());
            this.playEvent = ItemStack.EMPTY;
        }
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        this.recipeIndex = tag.getInteger("RecipeIndex");
        if (tag.hasKey("PlayEvent")) {
            this.playEvent = new ItemStack(tag.getCompoundTag("PlayEvent"));
        }
        boolean wasFlipped = this.flipped;
        this.flipped = tag.getBoolean("Flipped");
        if (clientPacket && this.world != null && wasFlipped != this.flipped) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return side != EnumFacing.DOWN;
        }
        return super.hasCapability(capability, side);
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && side != EnumFacing.DOWN) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        return super.getCapability(capability, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void tickAudio() {
        super.tickAudio();
        if (this.getSpeed() == 0 || this.playEvent.isEmpty()) {
            return;
        }
        boolean wood = this.playEvent.getItem() instanceof ItemBlock item
            && item.getBlock().getSoundType(item.getBlock().getDefaultState(), this.world, this.pos, null)
                == SoundType.WOOD;
        this.playEvent = ItemStack.EMPTY;
        (wood ? AllSoundEvents.SAW_ACTIVATE_WOOD : AllSoundEvents.SAW_ACTIVATE_STONE)
            .playAt(this.world, this.pos, 3, 1, true);
    }
}

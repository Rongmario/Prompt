/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.saw;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.material.Material;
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
 * <p>Create hands its results to a belt or a funnel where one is there to take them. This saw
 * looks for neither, so it always throws them. See {@code docs/divergences.md}.
 */
public class SawBlockEntity extends BlockBreakingKineticBlockEntity {

    public final ProcessingInventory inventory = new ProcessingInventory(this::start);

    /** Cycles so an item with several cutting recipes gives a different one each pass. */
    private int recipeIndex;

    private FilteringBehaviour filtering;

    public SawBlockEntity() {
        this.inventory.remainingTime = -1;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.filtering = new FilteringBehaviour(this));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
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
        return super.canBreak(stateToBreak, hardness) && isSawable(stateToBreak);
    }

    /**
     * Create fells a whole tree through its own {@code TreeCutter}. Prompt has not ported that, so
     * the saw takes one log or leaf block at a time.
     */
    public static boolean isSawable(IBlockState state) {
        Material material = state.getMaterial();
        return material == Material.WOOD || material == Material.LEAVES || material == Material.CACTUS
            || material == Material.PLANTS || material == Material.GOURD;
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
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        this.recipeIndex = tag.getInteger("RecipeIndex");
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
}

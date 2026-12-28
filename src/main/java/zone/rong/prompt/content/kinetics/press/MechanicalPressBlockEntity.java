/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.press;

import zone.rong.prompt.AllBlocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.item.Item;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinOperatingBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class MechanicalPressBlockEntity extends BasinOperatingBlockEntity
    implements PressingBehaviourSpecifics {

    public PressingBehaviour pressingBehaviour;

    private int tracksCreated;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.PRESS, AllAdvancements.COMPACTING, AllAdvancements.TRACK_CRAFTING);
        this.pressingBehaviour = new PressingBehaviour(this);
        behaviours.add(this.pressingBehaviour);
    }

    public PressingBehaviour getPressingBehaviour() {
        return this.pressingBehaviour;
    }

    /**
     * The head reaches a block and a half below, which is past what a single block's box covers.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -1.5D, 0).expand(0, 1.0D, 0);
    }

    @Override
    public boolean tryProcessInWorld(EntityItem itemEntity, boolean simulate) {
        ItemStack item = itemEntity.getItem();
        ProcessingRecipe recipe = ProcessingRecipes.PRESSING.find(item);
        if (recipe == null) {
            return false;
        }
        if (simulate) {
            return true;
        }

        this.pressingBehaviour.particleItems.add(item.copy());
        int inputs = this.canProcessInBulk() ? item.getCount() : 1;
        List<ItemStack> results = new ArrayList<>();
        for (int roll = 0; roll < inputs; roll++) {
            recipe.rollResults(this.world.rand).forEach(rolled -> ItemHelper.addToList(rolled, results));
        }

        results.forEach(this::onItemPressed);
        item.shrink(inputs);
        if (!item.isEmpty()) {
            itemEntity.setItem(item);
        } else if (results.isEmpty()) {
            itemEntity.setDead();
        } else {
            itemEntity.setItem(results.remove(0));
        }
        results.forEach(result -> this.eject(itemEntity, result));
        return true;
    }

    private void onItemPressed(ItemStack result) {
        this.award(AllAdvancements.PRESS);
        if (result.getItem() == Item.getItemFromBlock(AllBlocks.TRACK.get())) {
            this.tracksCreated += result.getCount();
        }
        if (this.tracksCreated >= 1000) {
            this.award(AllAdvancements.TRACK_CRAFTING);
            this.tracksCreated = 0;
        }
    }

    @Override
    protected AllAdvancements getProcessedRecipeTrigger() {
        return AllAdvancements.COMPACTING;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TracksCreated", this.tracksCreated);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.tracksCreated = tag.getInteger("TracksCreated");
    }

    private void eject(EntityItem at, ItemStack stack) {
        EntityItem created = new EntityItem(this.world, at.posX, at.posY, at.posZ, stack);
        created.setDefaultPickupDelay();
        created.motionX = (this.world.rand.nextDouble() - 0.5D) * 0.1D;
        created.motionY = this.world.rand.nextDouble() * 0.1D;
        created.motionZ = (this.world.rand.nextDouble() - 0.5D) * 0.1D;
        this.world.spawnEntity(created);
    }

    @Override
    public @Nullable List<ItemStack> tryProcessOnBelt(ItemStack input, boolean simulate) {
        ProcessingRecipe recipe = ProcessingRecipes.PRESSING.find(input);
        if (recipe == null) {
            return null;
        }
        if (simulate) {
            return List.of();
        }
        this.pressingBehaviour.particleItems.add(input.copy());
        List<ItemStack> results = recipe.rollResults(this.world.rand);
        results.forEach(this::onItemPressed);
        return results;
    }

    @Override
    public boolean tryProcessInBasin(boolean simulate) {
        BasinBlockEntity basin = this.getBasin();
        if (basin == null || this.currentRecipe == null) {
            return false;
        }
        if (simulate) {
            return true;
        }

        IItemHandler inputs = basin.getInputInventory();
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            ItemStack input = inputs.getStackInSlot(slot);
            if (!input.isEmpty()) {
                this.pressingBehaviour.particleItems.add(input.copy());
            }
        }
        this.applyBasinRecipe();
        return true;
    }

    @Override
    protected List<ProcessingRecipe> getMatchingRecipes() {
        return ProcessingRecipes.COMPACTING.all();
    }

    @Override
    protected void startProcessingBasin() {
        // Create's guard: a cycle already past its halfway mark has spent its chance to apply.
        if (this.pressingBehaviour.running && this.pressingBehaviour.runningTicks > PressingBehaviour.CYCLE / 2) {
            return;
        }
        this.pressingBehaviour.start(PressingBehaviour.Mode.BASIN);
    }

    @Override
    protected void onBasinRemoved() {
        this.pressingBehaviour.particleItems.clear();
        this.pressingBehaviour.running = false;
        this.pressingBehaviour.runningTicks = 0;
        this.currentRecipe = null;
        this.sendData();
    }

    @Override
    public boolean isRunning() {
        return this.pressingBehaviour.running;
    }

    @Override
    public void onPressingCompleted() {
        if (!this.pressingBehaviour.inWorld()) {
            this.scheduleBasinCheck();
        }
    }

    @Override
    public boolean canProcessInBulk() {
        return false;
    }

    @Override
    public int getParticleAmount() {
        return 15;
    }

    @Override
    public float getKineticSpeed() {
        return this.getSpeed();
    }
}

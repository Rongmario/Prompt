/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.press;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinOperatingBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class MechanicalPressBlockEntity extends BasinOperatingBlockEntity
    implements PressingBehaviourSpecifics {

    public PressingBehaviour pressingBehaviour;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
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
        List<ItemStack> results = recipe.rollResults(this.world.rand);
        if (results.isEmpty()) {
            return true;
        }

        if (this.canProcessInBulk() || item.getCount() == 1) {
            int inputs = item.getCount();
            ItemStack first = results.get(0);
            first.setCount(first.getCount() * inputs);
            itemEntity.setItem(first);
            for (int index = 1; index < results.size(); index++) {
                ItemStack extra = results.get(index);
                extra.setCount(extra.getCount() * inputs);
                this.eject(itemEntity, extra);
            }
            return true;
        }

        item.shrink(1);
        results.forEach(result -> this.eject(itemEntity, result));
        return true;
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
        return recipe.rollResults(this.world.rand);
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

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.simple.DeferralBehaviour;

/**
 * A kinetic machine that works on the basin two blocks below it.
 *
 * <p>The search for a recipe is deferred rather than run every tick. Anything that could change
 * the answer, a speed change, a new ingredient, a freed output slot, schedules a check instead.
 */
public abstract class BasinOperatingBlockEntity extends KineticBlockEntity {

    protected DeferralBehaviour basinChecker;
    protected boolean basinRemoved;

    protected @Nullable ProcessingRecipe currentRecipe;

    protected BasinOperatingBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.basinChecker = new DeferralBehaviour(this, this::updateBasin);
        behaviours.add(this.basinChecker);
    }

    public void scheduleBasinCheck() {
        if (this.basinChecker != null) {
            this.basinChecker.scheduleUpdate();
        }
    }

    public abstract boolean isRunning();

    protected abstract void onBasinRemoved();

    /**
     * Picks a recipe and starts it. Returning false leaves the check scheduled, which is how the
     * machine waits out its own cycle instead of polling.
     */
    protected boolean updateBasin() {
        if (this.getSpeed() == 0) {
            return true;
        }
        if (this.isRunning()) {
            return false;
        }
        if (this.world == null || this.world.isRemote) {
            return true;
        }

        BasinBlockEntity basin = this.getBasin();
        if (basin == null) {
            return true;
        }
        if (!basin.canContinueProcessing()) {
            return true;
        }

        // The most ingredients win, or a recipe would never run next to one that needs less.
        ProcessingRecipe best = null;
        for (ProcessingRecipe recipe : this.getMatchingRecipes()) {
            if ((best == null
                || recipe.getItemIngredients().size() > best.getItemIngredients().size())
                && BasinRecipe.match(basin, recipe)) {
                best = recipe;
            }
        }

        basin.clearContentsChanged();
        if (best != null) {
            this.currentRecipe = best;
            this.startProcessingBasin();
            this.sendData();
        }
        return true;
    }

    protected abstract List<ProcessingRecipe> getMatchingRecipes();

    protected void startProcessingBasin() {}

    protected void applyBasinRecipe() {
        if (this.currentRecipe == null) {
            return;
        }
        BasinBlockEntity basin = this.getBasin();
        if (basin == null) {
            return;
        }
        if (BasinRecipe.apply(basin, this.currentRecipe)) {
            AllAdvancements earned = this.getProcessedRecipeTrigger();
            if (earned != null) {
                this.award(earned);
            }
            basin.notifyChangeOfContents();
        }
    }

    /** What getting a recipe out of the basin earns. */
    protected @Nullable AllAdvancements getProcessedRecipeTrigger() {
        return null;
    }

    public @Nullable BasinBlockEntity getBasin() {
        if (this.world == null) {
            return null;
        }
        TileEntity below = this.world.getTileEntity(this.pos.down(2));
        return below instanceof BasinBlockEntity basin ? basin : null;
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.scheduleBasinCheck();
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        super.onNeighborChanged(neighborPos);
        this.checkBasinPresence();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        this.checkBasinPresence();
    }

    private void checkBasinPresence() {
        boolean present = this.getBasin() != null;
        if (present) {
            if (this.basinRemoved) {
                this.basinRemoved = false;
                this.scheduleBasinCheck();
            }
            return;
        }
        if (!this.basinRemoved) {
            this.basinRemoved = true;
            this.onBasinRemoved();
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setBoolean("BasinRemoved", this.basinRemoved);
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.basinRemoved = tag.getBoolean("BasinRemoved");
    }
}

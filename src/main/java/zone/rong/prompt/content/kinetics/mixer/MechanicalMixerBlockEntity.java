/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mixer;

import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.AllSoundEvents;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinOperatingBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import zone.rong.prompt.foundation.item.SmartInventory;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A forty tick cycle. The head drops over the first twenty, the recipe is applied at the bottom
 * once the processing countdown runs out, and the head lifts over the last twenty.
 */
public class MechanicalMixerBlockEntity extends BasinOperatingBlockEntity {

    private static final int CYCLE = 40;
    private static final int BOTTOM = 20;

    public int runningTicks;
    public boolean running;

    /** Negative while nothing is being processed, so the first tick at the bottom sets the length. */
    private int processingTicks = -1;

    /**
     * Rises over the first twenty ticks on a cosine, holds, then falls again. The seven sixteenths
     * is the head's resting height.
     */
    public float getRenderedHeadOffset(float partialTicks) {
        float offset = 0;
        if (this.running) {
            if (this.runningTicks < BOTTOM) {
                offset = cosineEase((this.runningTicks + partialTicks) / BOTTOM);
            } else if (this.runningTicks == BOTTOM) {
                offset = 1;
            } else {
                offset = cosineEase((CYCLE - this.runningTicks - partialTicks) / BOTTOM);
            }
        }
        return offset + 7.0F / 16.0F;
    }

    private static float cosineEase(float progress) {
        return (2.0F - MathHelper.cos(progress * (float) Math.PI)) / 2.0F - 0.5F;
    }

    /**
     * The head spins twice as fast at the bottom of the cycle, and half speed while idle.
     */
    public float getRenderedHeadRotationSpeed(float partialTicks) {
        float speed = this.getSpeed();
        if (!this.running) {
            return speed / 2.0F;
        }
        return this.runningTicks >= 15 && this.runningTicks <= BOTTOM ? speed * 2.0F : speed;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.MIXER);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -1.5D, 0);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.runningTicks >= CYCLE) {
            this.running = false;
            this.runningTicks = 0;
            this.scheduleBasinCheck();
            return;
        }

        if (!this.running || this.world == null) {
            return;
        }

        float speed = Math.abs(this.getSpeed());

        if (this.world.isRemote && this.runningTicks == BOTTOM) {
            this.spawnParticles();
        }

        // Losing the rotation mid cycle runs the animation back out rather than freezing the head.
        if (speed == 0 || !this.isSpeedRequirementFulfilled()) {
            if (this.runningTicks < BOTTOM) {
                this.runningTicks = CYCLE - this.runningTicks;
            } else if (this.runningTicks == BOTTOM) {
                this.runningTicks++;
            }
        }

        if (!this.world.isRemote && this.runningTicks == BOTTOM) {
            if (this.processingTicks < 0) {
                this.processingTicks = this.processingTime(speed);
            } else if (--this.processingTicks == 0) {
                this.processingTicks = -1;
                this.runningTicks++;
                this.applyBasinRecipe();
                this.sendData();
            }
        }

        if (this.runningTicks != BOTTOM) {
            this.runningTicks++;
        }
    }

    /**
     * Create's formula. A recipe's own duration scales it, and doubling the speed takes one step
     * off the log, so going faster shortens the wait by a fixed fraction rather than linearly.
     */
    private int processingTime(float speed) {
        float recipeSpeed = 1.0F;
        if (this.currentRecipe != null && this.currentRecipe.getProcessingDuration() != 0) {
            recipeSpeed = this.currentRecipe.getProcessingDuration() / 100.0F;
        }
        int steps = MathHelper.log2((int) Math.max(1.0F, 512.0F / Math.max(1.0F, speed)));
        return Math.max(steps * MathHelper.ceil(recipeSpeed * 15.0F) + 1, 1);
    }

    @Override
    protected List<ProcessingRecipe> getMatchingRecipes() {
        return ProcessingRecipes.MIXING.all();
    }

    @Override
    protected void startProcessingBasin() {
        if (this.running && this.runningTicks <= BOTTOM) {
            return;
        }
        this.running = true;
        this.runningTicks = 0;
    }

    @Override
    protected void onBasinRemoved() {
        if (!this.running) {
            return;
        }
        this.runningTicks = CYCLE;
        this.running = false;
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    /**
     * Flings a little of everything the basin holds out of the sides of the head.
     */
    private void spawnParticles() {
        BasinBlockEntity basin = this.getBasin();
        if (basin == null) {
            return;
        }

        for (SmartInventory inventory : new SmartInventory[] { basin.getInputInventory(),
            basin.getOutputInventory() }) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    this.spillParticle(EnumParticleTypes.ITEM_CRACK, null,
                        Item.getIdFromItem(stack.getItem()), stack.getMetadata());
                }
            }
        }
        for (SmartFluidTankBehaviour tanks : new SmartFluidTankBehaviour[] { basin.getInputTanks(),
            basin.getOutputTanks() }) {
            tanks.forEach(segment -> this.spillFluid(segment.getTank().getFluid()));
        }
    }

    /** An untinted fluid with a block throws that block's texture, a tinted one swirls its colour. */
    private void spillFluid(@Nullable FluidStack fluid) {
        if (fluid == null || fluid.amount <= 0) {
            return;
        }
        int color = fluid.getFluid().getColor(fluid);
        Block block = fluid.getFluid().getBlock();
        if ((color & 0xFFFFFF) == 0xFFFFFF && block != null) {
            this.spillParticle(EnumParticleTypes.BLOCK_CRACK, null, Block.getStateId(block.getDefaultState()));
            return;
        }
        this.spillParticle(EnumParticleTypes.SPELL_MOB, new Vec3d((color >> 16 & 0xFF) / 255.0D,
            (color >> 8 & 0xFF) / 255.0D, (color & 0xFF) / 255.0D));
    }

    private void spillParticle(EnumParticleTypes type, @Nullable Vec3d speed, int... data) {
        float angle = this.world.rand.nextFloat() * 360.0F;
        Vec3d offset = VecHelper.rotate(new Vec3d(0, 0, 0.25D), angle, EnumFacing.Axis.Y);
        Vec3d target = VecHelper.rotate(offset, this.getSpeed() > 0 ? 25 : -25, EnumFacing.Axis.Y)
            .add(0, 0.25D, 0)
            .subtract(offset);

        Vec3d motion = speed != null ? speed : target;
        this.world.spawnParticle(type,
            this.pos.getX() + 0.5D + offset.x, this.pos.getY() - 1.25D, this.pos.getZ() + 0.5D + offset.z,
            motion.x, motion.y, motion.z, data);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setBoolean("Running", this.running);
        result.setInteger("Ticks", this.runningTicks);
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.running = tag.getBoolean("Running");
        this.runningTicks = tag.getInteger("Ticks");
    }

    @Override
    protected AllAdvancements getProcessedRecipeTrigger() {
        return AllAdvancements.MIXER;
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void tickAudio() {
        super.tickAudio();
        boolean slow = Math.abs(this.getSpeed()) < 65;
        if (this.runningTicks == BOTTOM && !(slow && AnimationTickHolder.getTicks() % 2 == 0)) {
            AllSoundEvents.MIXING.playAt(this.world, this.pos, 0.75F, 1, true);
        }
    }
}

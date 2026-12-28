/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.millstone;

import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.client.SoundScapes;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

public class MillstoneBlockEntity extends KineticBlockEntity {

    public final ItemStackHandler inputInv = new ItemStackHandler(1);
    public final ItemStackHandler outputInv = new ItemStackHandler(9);

    private final MillstoneInventory inventory = new MillstoneInventory();

    public int timer;

    private ProcessingRecipe lastRecipe;

    public IItemHandler getInventory() {
        return this.inventory;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.MILLSTONE);
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getSpeed() == 0) {
            return;
        }
        for (int slot = 0; slot < this.outputInv.getSlots(); slot++) {
            if (this.outputInv.getStackInSlot(slot).getCount() == this.outputInv.getSlotLimit(slot)) {
                return;
            }
        }

        if (this.timer > 0) {
            this.timer -= this.getProcessingSpeed();
            if (this.world.isRemote) {
                this.spawnParticles();
                return;
            }
            if (this.timer <= 0) {
                this.process();
            }
            return;
        }

        ItemStack input = this.inputInv.getStackInSlot(0);
        if (input.isEmpty()) {
            return;
        }

        if (this.lastRecipe == null || !this.lastRecipe.matches(input)) {
            ProcessingRecipe recipe = ProcessingRecipes.MILLING.find(input);
            // No recipe still costs a hundred ticks, so a wrong item does not spin the lookup
            // every tick.
            this.timer = recipe == null ? 100 : recipe.getProcessingDuration();
            this.lastRecipe = recipe;
            this.sendData();
            return;
        }

        this.timer = this.lastRecipe.getProcessingDuration();
        this.sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inputInv);
        ItemHelper.dropContents(this.world, this.pos, this.outputInv);
    }

    private void process() {
        ItemStack input = this.inputInv.getStackInSlot(0);
        if (this.lastRecipe == null || !this.lastRecipe.matches(input)) {
            this.lastRecipe = ProcessingRecipes.MILLING.find(input);
            if (this.lastRecipe == null) {
                return;
            }
        }

        input.shrink(1);
        this.inputInv.setStackInSlot(0, input);
        this.lastRecipe.rollResults(this.world.rand)
            .forEach(stack -> ItemHandlerHelper.insertItemStacked(this.outputInv, stack, false));
        this.award(AllAdvancements.MILLSTONE);

        this.sendData();
        this.markDirty();
    }

    /**
     * A grain of the item being ground, flung off the rim in the direction of travel.
     */
    private void spawnParticles() {
        ItemStack input = this.inputInv.getStackInSlot(0);
        if (input.isEmpty()) {
            return;
        }

        float angle = this.world.rand.nextFloat() * 360.0F;
        Vec3d offset = VecHelper.rotate(new Vec3d(0, 0, 0.5D), angle, EnumFacing.Axis.Y);
        Vec3d target = VecHelper.rotate(offset, this.getSpeed() > 0 ? 25 : -25, EnumFacing.Axis.Y);
        Vec3d at = offset.add(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);
        Vec3d motion = target.subtract(offset);

        this.world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y, at.z,
            motion.x, motion.y, motion.z,
            Item.getIdFromItem(input.getItem()), input.getMetadata());
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setInteger("Timer", this.timer);
        result.setTag("InputInventory", this.inputInv.serializeNBT());
        result.setTag("OutputInventory", this.outputInv.serializeNBT());
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.timer = tag.getInteger("Timer");
        this.inputInv.deserializeNBT(tag.getCompoundTag("InputInventory"));
        this.outputInv.deserializeNBT(tag.getCompoundTag("OutputInventory"));
    }

    /**
     * One tick of progress per sixteen units of speed, so a faster cog grinds faster.
     */
    public int getProcessingSpeed() {
        return Math.max(1, Math.min(512, (int) Math.abs(this.getSpeed() / 16.0F)));
    }

    private boolean canProcess(ItemStack stack) {
        return ProcessingRecipes.MILLING.find(stack) != null;
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        return super.getCapability(capability, side);
    }

    /**
     * Input goes in, output comes out, and neither direction works on the other inventory.
     */
    private class MillstoneInventory extends CombinedInvWrapper {

        MillstoneInventory() {
            super(MillstoneBlockEntity.this.inputInv, MillstoneBlockEntity.this.outputInv);
        }

        private boolean isOutput(int slot) {
            return this.getHandlerFromIndex(this.getIndexForSlot(slot)) == MillstoneBlockEntity.this.outputInv;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !this.isOutput(slot) && MillstoneBlockEntity.this.canProcess(stack)
                && super.isItemValid(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return this.isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return this.isOutput(slot) ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void tickAudio() {
        super.tickAudio();
        float speed = Math.abs(this.getSpeed());
        if (speed != 0 && !this.inputInv.getStackInSlot(0).isEmpty()) {
            SoundScapes.play(SoundScapes.AmbienceGroup.MILLING, this.pos,
                MathHelper.clamp(speed / 256 + 0.45F, 0.85F, 1));
        }
    }
}

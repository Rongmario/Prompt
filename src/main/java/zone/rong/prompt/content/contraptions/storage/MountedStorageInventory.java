/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.storage;

import javax.annotation.Nonnull;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.items.IItemHandlerModifiable;

import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Mounted storage as a vanilla chest screen reads it, open for as long as the player stays near. */
public class MountedStorageInventory implements IInventory {

    private final IItemHandlerModifiable handler;
    private final AbstractContraptionEntity entity;
    private final BlockPos localPos;

    public MountedStorageInventory(IItemHandlerModifiable handler, AbstractContraptionEntity entity,
                                   BlockPos localPos) {
        this.handler = handler;
        this.entity = entity;
        this.localPos = localPos;
    }

    /** Closes every screen onto this structure, before what it carries goes anywhere else. */
    public static void closeAll(AbstractContraptionEntity entity) {
        for (EntityPlayer player : entity.world.playerEntities) {
            if (player.openContainer instanceof ContainerChest chest
                && chest.getLowerChestInventory() instanceof MountedStorageInventory open
                && open.entity == entity) {
                player.closeScreen();
            }
        }
    }

    private Vec3d position() {
        return this.entity.toGlobalVector(VecHelper.getCenterOf(this.localPos), 1.0F);
    }

    private void play(SoundEvent sound) {
        Vec3d at = this.position();
        this.entity.world.playSound(null, at.x, at.y, at.z, sound, SoundCategory.BLOCKS, 0.75F, 1.0F);
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        Vec3d at = this.position();
        return !this.entity.isDead && player.getDistanceSq(at.x, at.y, at.z) < 8 * 8;
    }

    @Override
    public void openInventory(EntityPlayer player) {
        this.play(SoundEvents.BLOCK_CHEST_OPEN);
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        this.play(SoundEvents.BLOCK_CHEST_CLOSE);
    }

    @Override
    public int getSizeInventory() {
        return this.handler.getSlots();
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < this.handler.getSlots(); slot++) {
            if (!this.handler.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Nonnull
    public ItemStack getStackInSlot(int slot) {
        return this.handler.getStackInSlot(slot);
    }

    @Override
    @Nonnull
    public ItemStack decrStackSize(int slot, int count) {
        return this.handler.extractItem(slot, count, false);
    }

    @Override
    @Nonnull
    public ItemStack removeStackFromSlot(int slot) {
        ItemStack stack = this.handler.getStackInSlot(slot);
        this.handler.setStackInSlot(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, @Nonnull ItemStack stack) {
        this.handler.setStackInSlot(slot, stack);
    }

    @Override
    public boolean isItemValidForSlot(int slot, @Nonnull ItemStack stack) {
        return this.handler.isItemValid(slot, stack);
    }

    @Override
    public void clear() {
        for (int slot = 0; slot < this.handler.getSlots(); slot++) {
            this.handler.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        Block block = this.entity.getContraption().getBlocks().get(this.localPos).state().getBlock();
        return PromptLang.translateDirect("contraptions.moving_container",
            new TextComponentTranslation(block.getTranslationKey() + ".name"));
    }

    @Override
    public String getName() {
        return this.getDisplayName().getUnformattedText();
    }

    @Override
    public boolean hasCustomName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {}

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {}

    @Override
    public int getFieldCount() {
        return 0;
    }
}

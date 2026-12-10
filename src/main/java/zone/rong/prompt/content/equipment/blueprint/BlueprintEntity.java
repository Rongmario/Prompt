/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.blueprint;

import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllItems;

/**
 * A recipe pinned to a wall. It holds nine ghost items, and crafts them from the player's own
 * inventory when clicked.
 */
public class BlueprintEntity extends EntityHanging {

    public static final int SLOTS = 9;

    private final NonNullList<ItemStack> ghosts = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public BlueprintEntity(World world) {
        super(world);
    }

    public BlueprintEntity(World world, BlockPos pos, EnumFacing facing) {
        super(world, pos);
        this.updateFacingWithBoundingBox(facing);
    }

    public NonNullList<ItemStack> getGhosts() {
        return this.ghosts;
    }

    public void setGhost(int slot, ItemStack stack) {
        this.ghosts.set(slot, stack);
    }

    @Override
    public int getWidthPixels() {
        return 16;
    }

    @Override
    public int getHeightPixels() {
        return 16;
    }

    @Override
    public void onBroken(net.minecraft.entity.Entity breaker) {
        if (this.world.getGameRules().getBoolean("doEntityDrops")) {
            this.entityDropItem(new ItemStack(AllItems.CRAFTING_BLUEPRINT.get()), 0.0F);
        }
    }

    @Override
    public void playPlaceSound() {
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_PAINTING_PLACE, 1.0F, 1.0F);
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.world.isRemote) {
            return true;
        }
        if (player.isSneaking()) {
            this.write(player.getHeldItem(hand));
            return true;
        }
        this.craft(player);
        return true;
    }

    /** Sneaking with an item in hand fills the next free slot of the recipe. */
    private void write(ItemStack held) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (this.ghosts.get(slot).isEmpty() && !held.isEmpty()) {
                ItemStack ghost = held.copy();
                ghost.setCount(1);
                this.ghosts.set(slot, ghost);
                return;
            }
        }
        this.ghosts.clear();
    }

    /** Crafts the recipe once, out of what the player is carrying. */
    private void craft(EntityPlayer player) {
        InventoryCrafting grid = new InventoryCrafting(
            new net.minecraft.inventory.Container() {
                @Override
                public boolean canInteractWith(EntityPlayer target) {
                    return true;
                }
            }, 3, 3);
        for (int slot = 0; slot < SLOTS; slot++) {
            grid.setInventorySlotContents(slot, this.ghosts.get(slot).copy());
        }

        ItemStack result = CraftingManager.findMatchingResult(grid, this.world);
        if (result.isEmpty()) {
            return;
        }

        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack needed = this.ghosts.get(slot);
            if (!needed.isEmpty() && !take(player, needed)) {
                return;
            }
        }
        ItemHandlerHelper.giveItemToPlayer(player, result.copy());
    }

    private static boolean take(EntityPlayer player, ItemStack needed) {
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getItem() == needed.getItem()
                && stack.getMetadata() == needed.getMetadata()) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        tag.setByte("Facing", (byte) this.facingDirection.getIndex());
        NBTTagList list = new NBTTagList();
        for (ItemStack ghost : this.ghosts) {
            list.appendTag(ghost.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Ghosts", list);
        super.writeEntityToNBT(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        this.facingDirection = EnumFacing.byIndex(tag.getByte("Facing"));
        NBTTagList list = tag.getTagList("Ghosts", 10);
        for (int slot = 0; slot < Math.min(SLOTS, list.tagCount()); slot++) {
            this.ghosts.set(slot, new ItemStack(list.getCompoundTagAt(slot)));
        }
        super.readEntityFromNBT(tag);
        this.updateFacingWithBoundingBox(this.facingDirection);
    }
}

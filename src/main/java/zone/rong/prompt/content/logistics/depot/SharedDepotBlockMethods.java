/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.item.Item;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What every block carrying a {@link DepotBehaviour} does on click, on an item landing and for a
 * comparator. The depot and the saw both use it.
 */
public final class SharedDepotBlockMethods {

    private SharedDepotBlockMethods() {}

    public static DepotBehaviour get(IBlockAccess world, BlockPos pos) {
        return BlockEntityBehaviour.get(world, pos, DepotBehaviour.TYPE);
    }

    public static boolean onUse(World world, BlockPos pos, EntityPlayer player, EnumHand hand,
                                EnumFacing side) {
        if (side != EnumFacing.UP) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        DepotBehaviour behaviour = get(world, pos);
        if (behaviour == null) {
            return false;
        }

        ItemStack held = player.getHeldItem(hand);
        ItemStack onDepot = behaviour.getHeldItemStack();
        if (!onDepot.isEmpty()) {
            player.inventory.placeItemBackInInventory(world, onDepot);
            behaviour.removeHeldItem();
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.2F,
                1.0F + world.rand.nextFloat());
        }
        ItemStackHandler outputs = behaviour.getOutputBuffer();
        for (int slot = 0; slot < outputs.getSlots(); slot++) {
            player.inventory.placeItemBackInInventory(world, outputs.extractItem(slot, 64, false));
        }

        if (!held.isEmpty() && held.getItem() != Item.getItemFromBlock(AllBlocks.MECHANICAL_ARM.get())) {
            TransportedItemStack transported = new TransportedItemStack(held);
            transported.insertedFrom = player.getHorizontalFacing();
            transported.prevBeltPosition = 0.25F;
            transported.beltPosition = 0.25F;
            behaviour.setHeldItem(transported);
            player.setHeldItem(hand, ItemStack.EMPTY);
            AllSoundEvents.DEPOT_SLIDE.playOnServer(world, pos);
        }
        behaviour.blockEntity.markDirty();
        behaviour.blockEntity.sendData();
        return true;
    }

    /**
     * An item dropped onto a depot lands on it rather than bouncing off.
     */
    public static void onLanded(World world, Entity entity) {
        if (world.isRemote || entity.isDead
            || !(entity instanceof EntityItem || entity instanceof PackageEntity)) {
            return;
        }
        ItemStack stack = entity instanceof EntityItem item ? item.getItem()
            : ((PackageEntity) entity).getBox();
        if (stack.isEmpty()) {
            return;
        }
        BlockPos pos = new BlockPos(entity);
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(world, pos, DirectBeltInputBehaviour.TYPE);
        if (input == null) {
            return;
        }
        ItemStack remainder = input.handleInsertion(stack.copy(), EnumFacing.DOWN, false);
        if (entity instanceof EntityItem item) {
            item.setItem(remainder);
        }
        if (remainder.isEmpty()) {
            entity.setDead();
        }
    }

    public static int getComparatorInputOverride(World world, BlockPos pos) {
        DepotBehaviour behaviour = get(world, pos);
        if (behaviour == null) {
            return 0;
        }
        float filled = (float) behaviour.getPresentStackSize() / behaviour.getMaxStackSize();
        return MathHelper.clamp(
            MathHelper.floor(filled * 14.0F) + (filled > 0 ? 1 : 0), 0, 15);
    }
}

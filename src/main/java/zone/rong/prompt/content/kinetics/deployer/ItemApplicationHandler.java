/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.advancement.AllAdvancements;

/**
 * Applies an item to a placed block by right clicking it, which is how casings are made.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ItemApplicationHandler {

    private ItemApplicationHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        EntityPlayer player = event.getEntityPlayer();
        if (event.getItemStack().isEmpty() || !world.isBlockModifiable(player, pos)) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        ProcessingRecipe recipe = ProcessingRecipes.ITEM_APPLICATION.find(
            new ItemStack(Item.getItemFromBlock(block), 1, block.damageDropped(state)),
            event.getItemStack());
        if (recipe == null) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (world.isRemote) {
            return;
        }

        world.playSound(null, pos, SoundEvents.BLOCK_METAL_BREAK, SoundCategory.PLAYERS, 1.0F, 1.45F);
        world.destroyBlock(pos, false);
        boolean placed = false;
        AllAdvancements casing = null;
        for (ItemStack result : recipe.rollResults(world.rand)) {
            if (!placed && result.getItem() instanceof ItemBlock item) {
                world.setBlockState(pos,
                    item.getBlock().getStateFromMeta(item.getMetadata(result.getMetadata())));
                placed = true;
                casing = casingAdvancement(result);
                result.shrink(1);
            }
            if (!result.isEmpty()) {
                Block.spawnAsEntity(world, pos, result);
            }
        }
        if (casing != null) {
            casing.awardTo(player);
        }
        if (!recipe.shouldKeepHeldItem() && !player.isCreative()) {
            useUp(player, event.getHand());
        }
    }

    /** Wears a tool by one, or takes one of anything else and leaves what it was held in. */
    /** What making this casing earns, or null for anything else. */
    static @Nullable AllAdvancements casingAdvancement(ItemStack made) {
        Block block = Block.getBlockFromItem(made.getItem());
        if (block == AllBlocks.ANDESITE_CASING.get()) {
            return AllAdvancements.ANDESITE_CASING;
        }
        if (block == AllBlocks.BRASS_CASING.get()) {
            return AllAdvancements.BRASS_CASING;
        }
        if (block == AllBlocks.COPPER_CASING.get()) {
            return AllAdvancements.COPPER_CASING;
        }
        return block == AllBlocks.RAILWAY_CASING.get() ? AllAdvancements.TRAIN_CASING : null;
    }

    static void useUp(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (held.isItemStackDamageable()) {
            held.damageItem(1, player);
            return;
        }
        ItemStack leftover = ForgeHooks.getContainerItem(held);
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(hand, leftover);
        } else if (!leftover.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player, leftover);
        }
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The linked controller. It holds six frequency pairs, each bound by clicking a redstone link,
 * and transmits on them while the matching key is held.
 *
 * <p>Create binds and shows the slots in a screen with its own item slots. Clicking a link copies
 * that link's pair into the next slot instead, and sneak-clicking the air clears them all. See
 * {@code docs/divergences.md}.
 */
public class LinkedControllerItem extends Item {

    /** One per key the controller listens to. */
    public static final int SLOTS = 6;

    public LinkedControllerItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos,
                                           EnumFacing side, float hitX, float hitY, float hitZ,
                                           EnumHand hand) {
        IBlockState state = world.getBlockState(pos);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (player.isSneaking() || !(blockEntity instanceof RedstoneLinkBlockEntity link)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            ItemStack stack = player.getHeldItem(hand);
            int slot = bindNext(stack, link.getFirstFrequency(), link.getSecondFrequency());
            PromptLang.translate("linked_controller.key_bound", slot + 1).sendStatus(player);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (!world.isRemote) {
                clearBindings(stack);
                PromptLang.translate("linked_controller.cleared").sendStatus(player);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (world.isRemote) {
            LinkedControllerClientHandler.toggleActive();
        }
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, 2);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static void clearBindings(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        tag.removeTag("Frequencies");
        tag.removeTag("NextSlot");
        if (tag.isEmpty()) {
            stack.setTagCompound(null);
        }
    }

    /** Writes the pair into the next slot, wrapping round, and returns which slot that was. */
    private static int bindNext(ItemStack stack, ItemStack first, ItemStack second) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            stack.setTagCompound(tag = new NBTTagCompound());
        }
        NBTTagList slots = tag.getTagList("Frequencies", 10);
        while (slots.tagCount() < SLOTS) {
            slots.appendTag(new NBTTagCompound());
        }
        int slot = tag.getInteger("NextSlot") % SLOTS;
        NBTTagCompound pair = new NBTTagCompound();
        pair.setTag("First", first.writeToNBT(new NBTTagCompound()));
        pair.setTag("Second", second.writeToNBT(new NBTTagCompound()));
        slots.set(slot, pair);
        tag.setTag("Frequencies", slots);
        tag.setInteger("NextSlot", (slot + 1) % SLOTS);
        return slot;
    }

    /** The pairs the given keys are bound to, skipping keys that were never bound. */
    public static List<FrequencyPair> getFrequencies(ItemStack stack, List<Integer> slots) {
        List<FrequencyPair> pairs = new ArrayList<>();
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return pairs;
        }
        NBTTagList list = tag.getTagList("Frequencies", 10);
        for (int slot : slots) {
            if (slot < 0 || slot >= list.tagCount()) {
                continue;
            }
            NBTTagCompound pair = list.getCompoundTagAt(slot);
            ItemStack first = new ItemStack(pair.getCompoundTag("First"));
            ItemStack second = new ItemStack(pair.getCompoundTag("Second"));
            if (first.isEmpty() && second.isEmpty()) {
                continue;
            }
            pairs.add(new FrequencyPair(Frequency.of(first), Frequency.of(second)));
        }
        return pairs;
    }
}

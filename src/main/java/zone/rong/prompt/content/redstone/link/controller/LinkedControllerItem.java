/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
import zone.rong.prompt.Prompt;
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

/**
 * Six keys, each bound to a pair of frequencies. Sneak-use opens the slots, and sneak-using a link
 * waits for the key that should take its pair.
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
        ItemStack stack = player.getHeldItem(hand);
        if (!player.isAllowEdit()) {
            return EnumActionResult.PASS;
        }
        if (player.isSneaking()) {
            if (world.getTileEntity(pos) instanceof LecternControllerBlockEntity lectern) {
                if (!world.isRemote) {
                    lectern.swapControllers(stack, player, hand);
                }
                return EnumActionResult.SUCCESS;
            }
            return EnumActionResult.PASS;
        }
        if (world.getTileEntity(pos) instanceof RedstoneLinkBlockEntity) {
            if (world.isRemote) {
                LinkedControllerClientHandler.toggleBindMode(pos);
            }
            return EnumActionResult.SUCCESS;
        }
        if (world.getTileEntity(pos) instanceof LecternBlockEntity lectern
            && lectern.getBook().isEmpty()) {
            if (!world.isRemote) {
                LecternControllerBlock.replaceLectern(world, pos, state,
                    player.isCreative() ? stack.copy() : stack.splitStack(1));
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (!world.isRemote && hand == EnumHand.MAIN_HAND && player.isAllowEdit()) {
                player.openGui(Prompt.INSTANCE, PromptGuiHandler.LINKED_CONTROLLER, world, 0, 0, 0);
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

    /** The twelve frequency items, two to a key. */
    public static ItemStack getFrequencyItem(ItemStack controller, int index) {
        NBTTagCompound tag = controller.getTagCompound();
        if (tag == null) {
            return ItemStack.EMPTY;
        }
        NBTTagCompound pair = tag.getTagList("Frequencies", 10).getCompoundTagAt(index / 2);
        return new ItemStack(pair.getCompoundTag(index % 2 == 0 ? "First" : "Second"));
    }

    public static void setFrequencyItem(ItemStack controller, int index, ItemStack frequency) {
        NBTTagCompound tag = controller.getTagCompound();
        if (tag == null) {
            controller.setTagCompound(tag = new NBTTagCompound());
        }
        NBTTagList pairs = tag.getTagList("Frequencies", 10);
        while (pairs.tagCount() < SLOTS) {
            pairs.appendTag(new NBTTagCompound());
        }
        pairs.getCompoundTagAt(index / 2).setTag(index % 2 == 0 ? "First" : "Second",
            frequency.writeToNBT(new NBTTagCompound()));
        tag.setTag("Frequencies", pairs);
    }

    /** The pairs the given keys are bound to, skipping keys that were never bound. */
    public static List<FrequencyPair> getFrequencies(ItemStack stack, List<Integer> slots) {
        List<FrequencyPair> pairs = new ArrayList<>();
        for (int slot : slots) {
            if (slot < 0 || slot >= SLOTS) {
                continue;
            }
            ItemStack first = getFrequencyItem(stack, slot * 2);
            ItemStack second = getFrequencyItem(stack, slot * 2 + 1);
            if (first.isEmpty() && second.isEmpty()) {
                continue;
            }
            pairs.add(new FrequencyPair(Frequency.of(first), Frequency.of(second)));
        }
        return pairs;
    }
}

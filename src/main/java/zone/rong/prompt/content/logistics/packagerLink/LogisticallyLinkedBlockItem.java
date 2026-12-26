/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A stock link or stock ticker in item form, carrying the frequency it will join when placed.
 *
 * <p>An item with no frequency gets a fresh one on placement, and clicking a placed link copies
 * that link's frequency onto the item, which is how several links end up on one network. Using a
 * tuned item on thin air forgets the frequency again.
 */
public class LogisticallyLinkedBlockItem extends ItemBlock {

    private static final String FREQUENCY = "Frequency";

    public LogisticallyLinkedBlockItem(Block block) {
        super(block);
        this.setMaxStackSize(64);
    }

    @Nullable
    public static UUID getFrequency(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasUniqueId(FREQUENCY) ? tag.getUniqueId(FREQUENCY) : null;
    }

    public static void setFrequency(ItemStack stack, UUID frequency) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            stack.setTagCompound(tag = new NBTTagCompound());
        }
        tag.setUniqueId(FREQUENCY, frequency);
    }

    /** Copies a placed block's network onto the held item, unless it is locked to someone else. */
    public static void tune(ItemStack held, UUID network, EntityPlayer player) {
        if (!GlobalLogisticsManager.mayInteract(network, player)) {
            PromptLang.translate("logistically_linked.protected")
                .style(TextFormatting.RED).sendStatus(player);
            return;
        }
        setFrequency(held, network);
        PromptLang.translate("logistically_linked.tuned").sendStatus(player);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return getFrequency(stack) != null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        super.addInformation(stack, world, tooltip, flag);
        if (getFrequency(stack) != null) {
            tooltip.add(TextFormatting.GOLD
                + PromptLang.translateDirect("logistically_linked.tooltip").getFormattedText());
            tooltip.add(TextFormatting.GRAY + PromptLang
                .translateDirect("logistically_linked.tooltip_clear").getFormattedText());
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        // A click on a block that refused the placement ends up here too.
        if (getFrequency(stack) == null || this.rayTrace(world, player, false) != null) {
            return super.onItemRightClick(world, player, hand);
        }
        if (world.isRemote) {
            world.playSound(player, player.getPosition(), SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM,
                SoundCategory.BLOCKS, 0.75F, 1.0F);
        } else {
            stack.getTagCompound().removeTag(FREQUENCY + "Most");
            stack.getTagCompound().removeTag(FREQUENCY + "Least");
            if (stack.getTagCompound().isEmpty()) {
                stack.setTagCompound(null);
            }
            PromptLang.translate("logistically_linked.cleared").sendStatus(player);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState state) {
        boolean tuned = getFrequency(stack) != null;
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state)) {
            return false;
        }
        if (player != null && !world.isRemote) {
            PromptLang.translate(tuned ? "logistically_linked.connected"
                : "logistically_linked.new_network_started").sendStatus(player);
        }
        return true;
    }
}

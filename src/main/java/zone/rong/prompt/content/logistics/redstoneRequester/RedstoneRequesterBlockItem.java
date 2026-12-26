/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;

/** A requester in item form, which a stock keeper can write an order onto. */
public class RedstoneRequesterBlockItem extends LogisticallyLinkedBlockItem {

    private static final String REQUEST = "AutoRequest";

    public RedstoneRequesterBlockItem(Block block) {
        super(block);
    }

    public static void program(ItemStack stack, UUID network, PackageOrderWithCrafts order,
                               String address) {
        setFrequency(stack, network);
        NBTTagCompound request = order.write();
        request.setString("Address", address);
        stack.getTagCompound().setTag(REQUEST, request);
    }

    /** Puts the written order into a requester just placed from this item. */
    public static void load(ItemStack stack, RedstoneRequesterBlockEntity requester) {
        NBTTagCompound tag = stack.getSubCompound(REQUEST);
        if (tag != null) {
            requester.setOrder(PackageOrderWithCrafts.read(tag), tag.getString("Address"));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        NBTTagCompound tag = stack.getSubCompound(REQUEST);
        if (tag == null) {
            return;
        }
        for (BigItemStack entry : PackageOrderWithCrafts.read(tag).stacks()) {
            tooltip.add(TextFormatting.GRAY + entry.stack.getDisplayName() + " x" + entry.count);
        }
    }
}

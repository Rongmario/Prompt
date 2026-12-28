/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.foundation.utility.PromptLang;

/** A table cloth, which a stock keeper can write a shop's order onto. */
public class TableClothBlockItem extends ItemBlock {

    private static final String SHOP = "Shop";

    /** How far from its ticker a shop may stand. */
    private static final int RANGE = 128;

    public TableClothBlockItem(Block block) {
        super(block);
    }

    public static void program(ItemStack stack, BlockPos ticker, int dimension,
                               PackageOrderWithCrafts order, String address) {
        NBTTagCompound shop = order.write();
        shop.setString("Address", address);
        shop.setLong("Ticker", ticker.toLong());
        shop.setInteger("Dimension", dimension);
        stack.setTagInfo(SHOP, shop);
    }

    /** Opens shop on a cloth just placed from this item, when its ticker is near enough. */
    static void load(ItemStack stack, TableClothBlockEntity cloth, EntityPlayer player) {
        NBTTagCompound shop = stack.getSubCompound(SHOP);
        if (shop == null) {
            return;
        }
        BlockPos ticker = BlockPos.fromLong(shop.getLong("Ticker"));
        if (shop.getInteger("Dimension") != cloth.getWorld().provider.getDimension()
            || ticker.distanceSq(cloth.getPos()) >= RANGE * RANGE) {
            PromptLang.translate("redstone_requester.keeper_too_far_away")
                .style(TextFormatting.RED).sendStatus(player);
            return;
        }
        PromptLang.translate("redstone_requester.keeper_connected").sendStatus(player);
        cloth.openShop(player, ticker, PackageOrderWithCrafts.read(shop),
            shop.getString("Address"));
        AllAdvancements.TABLE_CLOTH_SHOP.awardTo(player);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return stack.getSubCompound(SHOP) != null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        NBTTagCompound shop = stack.getSubCompound(SHOP);
        if (shop == null) {
            return;
        }
        tooltip.add(TextFormatting.GOLD
            + PromptLang.translateDirect("table_cloth.shop_configured").getFormattedText());
        for (BigItemStack entry : PackageOrderWithCrafts.read(shop).stacks()) {
            tooltip.add(TextFormatting.GRAY + entry.stack.getDisplayName() + " x" + entry.count);
        }
    }
}

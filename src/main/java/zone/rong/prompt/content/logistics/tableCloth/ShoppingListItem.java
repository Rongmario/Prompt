/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.foundation.utility.PromptLang;

/** A shopping list, to hand to the stock keeper of the shops it was filled at. */
public class ShoppingListItem extends Item {

    private static final String ADDRESS = "Address";

    public ShoppingListItem() {
        this.setMaxStackSize(1);
    }

    static ItemStack of(ShoppingList list, String address) {
        ItemStack stack = new ItemStack(AllItems.SHOPPING_LIST.get());
        list.write(stack);
        stack.getTagCompound().setString(ADDRESS, address);
        return stack;
    }

    public static String getAddress(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString(ADDRESS) : "";
    }

    /** A sneaking click throws the list away. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (hand != EnumHand.MAIN_HAND || !player.isSneaking()) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (!world.isRemote) {
            PromptLang.translate("table_cloth.shopping_list_discarded").sendStatus(player);
        }
        player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1, 1);
        return new ActionResult<>(EnumActionResult.SUCCESS, ItemStack.EMPTY);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        ShoppingList list = ShoppingList.read(stack);
        if (list != null && world != null) {
            ShoppingList.Trade trade = list.bake(world, null);
            add(tooltip, trade.goods(), TextFormatting.GRAY);
            if (!trade.cost().isEmpty()) {
                tooltip.add(TextFormatting.GOLD + text("table_cloth.total_cost"));
                add(tooltip, trade.cost(), TextFormatting.YELLOW);
            }
        }
        tooltip.add(TextFormatting.GRAY + text("table_cloth.hand_to_shop_keeper"));
        tooltip.add(TextFormatting.DARK_GRAY + text("table_cloth.sneak_click_discard"));
    }

    private static void add(List<String> tooltip, InventorySummary items, TextFormatting style) {
        for (BigItemStack entry : items.getStacksByCount()) {
            tooltip.add(style + entry.stack.getDisplayName() + " x" + entry.count);
        }
    }

    private static String text(String key) {
        return PromptLang.translateDirect(key).getFormattedText();
    }
}

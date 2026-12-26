/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.logistics.filter.attribute.AttributeMode;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;
import zone.rong.prompt.foundation.utility.PromptLang;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/**
 * A list of items a machine should let through, or keep out. Create's attribute filter judges by
 * what an item is; this one and the package filter judge by which items are listed.
 */
public class FilterItem extends Item {

    public static final int SLOTS = 18;

    private static final String ITEMS = "Items";

    private static final String BLACKLIST = "Blacklist";

    private static final String RESPECT_NBT = "RespectNbt";

    private static final String ATTRIBUTES = "Attributes";

    private static final String MODE = "Mode";

    private static final String ADDRESS = "Address";

    private final Kind kind;

    public FilterItem(Kind kind) {
        this.kind = kind;
        this.setMaxStackSize(1);
    }

    public Kind getKind() {
        return this.kind;
    }

    public static boolean isFilter(ItemStack stack) {
        return stack.getItem() instanceof FilterItem;
    }

    public static List<ItemStack> getItems(ItemStack filter) {
        List<ItemStack> items = new ArrayList<>();
        NBTTagCompound tag = filter.getTagCompound();
        if (tag == null) {
            return items;
        }
        NBTTagList list = tag.getTagList(ITEMS, 10);
        for (int index = 0; index < list.tagCount(); index++) {
            ItemStack entry = new ItemStack(list.getCompoundTagAt(index));
            if (!entry.isEmpty()) {
                items.add(entry);
            }
        }
        return items;
    }

    public static void setItems(ItemStack filter, List<ItemStack> items) {
        NBTTagCompound tag = filter.hasTagCompound() ? filter.getTagCompound() : new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (ItemStack item : items) {
            list.appendTag(item.writeToNBT(new NBTTagCompound()));
        }
        if (list.isEmpty()) {
            tag.removeTag(ITEMS);
        } else {
            tag.setTag(ITEMS, list);
        }
        filter.setTagCompound(tag.isEmpty() ? null : tag);
    }

    public static boolean isBlacklist(ItemStack filter) {
        NBTTagCompound tag = filter.getTagCompound();
        return tag != null && tag.getBoolean(BLACKLIST);
    }

    public static void setBlacklist(ItemStack filter, boolean blacklist) {
        NBTTagCompound tag = filter.hasTagCompound() ? filter.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(BLACKLIST, blacklist);
        filter.setTagCompound(tag);
    }

    public static boolean respectsNbt(ItemStack filter) {
        NBTTagCompound tag = filter.getTagCompound();
        return tag != null && tag.getBoolean(RESPECT_NBT);
    }

    public static void setRespectNbt(ItemStack filter, boolean respect) {
        NBTTagCompound tag = filter.hasTagCompound() ? filter.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(RESPECT_NBT, respect);
        filter.setTagCompound(tag);
    }

    /** The address a package filter lets by. */
    public static String getAddress(ItemStack filter) {
        NBTTagCompound tag = filter.getTagCompound();
        return tag == null ? "" : tag.getString(ADDRESS);
    }

    public static void setAddress(ItemStack filter, String address) {
        NBTTagCompound tag = filter.hasTagCompound() ? filter.getTagCompound() : new NBTTagCompound();
        if (address.isEmpty()) {
            tag.removeTag(ADDRESS);
        } else {
            tag.setString(ADDRESS, address);
        }
        filter.setTagCompound(tag.isEmpty() ? null : tag);
    }

    private static boolean hasKey(ItemStack filter, String key) {
        return filter.hasTagCompound() && filter.getTagCompound().hasKey(key);
    }

    public static boolean hasAttributeSettings(ItemStack filter) {
        return hasKey(filter, ATTRIBUTES) || hasKey(filter, MODE);
    }

    public static AttributeMode getAttributeMode(ItemStack filter) {
        return hasKey(filter, MODE)
            ? AttributeMode.values()[Math.floorMod(filter.getTagCompound().getInteger(MODE),
                AttributeMode.values().length)]
            : AttributeMode.ANY;
    }

    public static List<ItemAttribute.Entry> getAttributes(ItemStack filter) {
        List<ItemAttribute.Entry> entries = new ArrayList<>();
        if (!hasKey(filter, ATTRIBUTES)) {
            return entries;
        }
        NBTTagList list = filter.getTagCompound().getTagList(ATTRIBUTES, 10);
        for (int index = 0; index < list.tagCount(); index++) {
            NBTTagCompound tag = list.getCompoundTagAt(index);
            ItemAttribute attribute = ItemAttribute.read(tag);
            if (attribute != null) {
                entries.add(new ItemAttribute.Entry(attribute, tag.getBoolean("Inverted")));
            }
        }
        return entries;
    }

    /** A filter left at its defaults carries no data, like a new one. */
    public static void setAttributes(ItemStack filter, AttributeMode mode,
                                     List<ItemAttribute.Entry> entries) {
        NBTTagCompound tag = filter.hasTagCompound() ? filter.getTagCompound() : new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (ItemAttribute.Entry entry : entries) {
            NBTTagCompound written = entry.attribute().write();
            written.setBoolean("Inverted", entry.inverted());
            list.appendTag(written);
        }
        tag.removeTag(ATTRIBUTES);
        tag.removeTag(MODE);
        if (!list.isEmpty()) {
            tag.setTag(ATTRIBUTES, list);
        }
        if (mode != AttributeMode.ANY) {
            tag.setInteger(MODE, mode.ordinal());
        }
        filter.setTagCompound(tag.isEmpty() ? null : tag);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack filter, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        if (GuiScreen.isShiftKeyDown()) {
            return;
        }
        if (this.kind == Kind.PACKAGE) {
            if (!getAddress(filter).isEmpty()) {
                tooltip.add(TextFormatting.GOLD + "\u2192 " + getAddress(filter));
            }
            return;
        }
        List<MutableComponent> summary = this.summary(filter);
        if (!summary.isEmpty()) {
            tooltip.add("");
            summary.forEach(line -> tooltip.add(line.getFormattedText()));
        }
    }

    /** The mode and the first four entries, or nothing for a blank filter. */
    private List<MutableComponent> summary(ItemStack filter) {
        List<MutableComponent> entries;
        String mode;
        if (this.kind == Kind.ATTRIBUTE) {
            entries = getAttributes(filter).stream()
                .map(entry -> Component.literal("- ").append(entry.format())).toList();
            mode = "gui.attribute_filter." + switch (getAttributeMode(filter)) {
                case ANY -> "allow_list_disjunctive";
                case ALL -> "allow_list_conjunctive";
                case DENY -> "deny_list";
            };
        } else {
            entries = getItems(filter).stream()
                .map(item -> Component.literal("- " + item.getDisplayName())
                    .withStyle(TextFormatting.GRAY))
                .toList();
            mode = isBlacklist(filter) ? "gui.filter.deny_list" : "gui.filter.allow_list";
        }
        if (entries.isEmpty()) {
            return List.of();
        }
        List<MutableComponent> summary = new ArrayList<>();
        summary.add(PromptLang.translateDirect(mode).withStyle(TextFormatting.GOLD));
        summary.addAll(entries.subList(0, Math.min(4, entries.size())));
        if (entries.size() > 4) {
            summary.add(Component.literal("- ...").withStyle(TextFormatting.DARK_GRAY));
        }
        return summary;
    }

    /** Whether a stack is the item in a filter slot. Wear only counts when matching data. */
    public static boolean testDirect(ItemStack filter, ItemStack stack, boolean matchNbt) {
        if (matchNbt) {
            return ItemHandlerHelper.canItemStacksStack(filter, stack);
        }
        if (PackageItem.isPackage(filter) && PackageItem.isPackage(stack)) {
            return true;
        }
        return !stack.isEmpty() && filter.getItem() == stack.getItem()
            && (filter.getItem().isDamageable() || filter.getMetadata() == stack.getMetadata());
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack filter = player.getHeldItem(hand);
        if (!world.isRemote) {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.FILTER, world,
                hand == EnumHand.MAIN_HAND ? 0 : 1, 0, 0);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, filter);
    }

    /** Create keeps three filters apart by what reads them, not by what they hold. */
    public enum Kind { LIST, ATTRIBUTE, PACKAGE }
}

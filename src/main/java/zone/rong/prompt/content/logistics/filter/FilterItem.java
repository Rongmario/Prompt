/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.filter;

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
import zone.rong.prompt.Prompt;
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
        tag.setTag(ITEMS, list);
        filter.setTagCompound(tag);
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

    /** Whether a machine holding this filter should accept the stack. */
    public static boolean test(ItemStack filter, ItemStack stack) {
        if (filter.isEmpty()) {
            return true;
        }
        if (!isFilter(filter)) {
            return matches(filter, stack, false);
        }

        boolean listed = false;
        for (ItemStack entry : getItems(filter)) {
            if (matches(entry, stack, respectsNbt(filter))) {
                listed = true;
                break;
            }
        }
        return isBlacklist(filter) != listed;
    }

    private static boolean matches(ItemStack filter, ItemStack stack, boolean matchNbt) {
        if (filter.getItem() != stack.getItem() || filter.getMetadata() != stack.getMetadata()) {
            return false;
        }
        return !matchNbt || ItemStack.areItemStackTagsEqual(filter, stack);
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

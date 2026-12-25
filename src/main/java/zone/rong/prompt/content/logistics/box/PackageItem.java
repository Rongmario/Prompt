/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.box;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageStyles.PackageStyle;
import zone.rong.prompt.foundation.utility.Glob;

/**
 * A sealed box of up to nine stacks, with an address it is routed by.
 *
 * <p>Create keeps the contents and the address in data components. 1.12.2 has none, so they go in
 * the stack's NBT under {@code Package}.
 */
public class PackageItem extends Item {

    public static final int SLOTS = 9;

    private static final String CONTENTS = "PackageContents";

    private static final String ADDRESS = "PackageAddress";

    private final PackageStyle style;

    private final boolean rare;

    public PackageItem(PackageStyle style) {
        this(style, false);
    }

    /** A rare box stays out of the pool a random package is drawn from. */
    public PackageItem(PackageStyle style, boolean rare) {
        this.style = style;
        this.rare = rare;
        this.setMaxStackSize(1);
        if (!rare) {
            PackageStyles.ALL_BOXES.add(this);
        }
    }

    public PackageStyle getStyle() {
        return this.style;
    }

    /** Every size shares one name, as in Create. */
    @Override
    public String getTranslationKey(ItemStack stack) {
        return "item." + Prompt.ID + (this.rare ? ".rare_package" : ".package");
    }

    public static boolean isPackage(ItemStack stack) {
        return stack.getItem() instanceof PackageItem;
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public Entity createEntity(World world, Entity location, ItemStack itemstack) {
        return PackageEntity.fromDroppedItem(world, location, itemstack);
    }

    public static ItemStack containing(List<ItemStack> stacks) {
        ItemStackHandler inventory = new ItemStackHandler(SLOTS);
        for (ItemStack stack : stacks) {
            ItemHandlerHelper.insertItemStacked(inventory, stack, false);
        }
        return containing(inventory);
    }

    public static ItemStack containing(ItemStackHandler stacks) {
        ItemStack box = PackageStyles.getRandomBox();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(CONTENTS, stacks.serializeNBT());
        box.setTagCompound(tag);
        return box;
    }

    public static ItemStackHandler getContents(ItemStack box) {
        ItemStackHandler inventory = new ItemStackHandler(SLOTS);
        NBTTagCompound tag = box.getTagCompound();
        if (tag != null && tag.hasKey(CONTENTS)) {
            inventory.deserializeNBT(tag.getCompoundTag(CONTENTS));
        }
        return inventory;
    }

    public static List<ItemStack> getContentsAsList(ItemStack box) {
        ItemStackHandler contents = getContents(box);
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < contents.getSlots(); slot++) {
            ItemStack stack = contents.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public static boolean isEmpty(ItemStack box) {
        return getContentsAsList(box).isEmpty();
    }

    public static void addAddress(ItemStack box, String address) {
        NBTTagCompound tag = box.getTagCompound();
        if (tag == null) {
            box.setTagCompound(tag = new NBTTagCompound());
        }
        tag.setString(ADDRESS, address);
    }

    public static void clearAddress(ItemStack box) {
        NBTTagCompound tag = box.getTagCompound();
        if (tag != null) {
            tag.removeTag(ADDRESS);
        }
    }

    public static String getAddress(ItemStack box) {
        NBTTagCompound tag = box.getTagCompound();
        return tag == null ? "" : tag.getString(ADDRESS);
    }

    /**
     * Whether a box addressed one way should be taken by a port filtering on the other. Either
     * side may be a {@link Glob}.
     */
    public static boolean matchAddress(ItemStack box, String address) {
        return matchAddress(getAddress(box), address);
    }

    public static boolean matchAddress(String boxAddress, String address) {
        if (address.isBlank()) {
            return boxAddress.isBlank();
        }
        if (address.equals("*") || boxAddress.equals("*") || address.equals(boxAddress)) {
            return true;
        }
        return address.matches(Glob.toRegexPattern(boxAddress, ""))
            || boxAddress.matches(Glob.toRegexPattern(address, ""));
    }

    public static float getWidth(ItemStack box) {
        return box.getItem() instanceof PackageItem item
            ? item.style.width() / 16.0F : 1.0F;
    }

    public static float getHeight(ItemStack box) {
        return box.getItem() instanceof PackageItem item
            ? item.style.height() / 16.0F : 1.0F;
    }

    public static float getRiggingOffset(ItemStack box) {
        return box.getItem() instanceof PackageItem item ? item.style.riggingOffset() : 16.0F;
    }
}

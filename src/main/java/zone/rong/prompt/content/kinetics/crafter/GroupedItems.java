/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.foundation.utility.Pointing;

/**
 * The partial crafting grid a chain of crafters passes along, keyed by position relative to the
 * crafter that holds it.
 */
public class GroupedItems {

    public final Map<Long, ItemStack> grid = new HashMap<>();

    public int minX;
    public int minY;
    public int maxX;
    public int maxY;
    public int width;
    public int height;

    private boolean statsReady;

    public GroupedItems() {}

    public GroupedItems(ItemStack stack) {
        this.grid.put(key(0, 0), stack);
    }

    public static long key(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    public static int x(long key) {
        return (int) (key >> 32);
    }

    public static int y(long key) {
        return (int) key;
    }

    /** Hands this grid to the next crafter along, shifted by the way this one points. */
    public void mergeOnto(GroupedItems other, Pointing pointing) {
        int xOffset = pointing == Pointing.LEFT ? 1 : pointing == Pointing.RIGHT ? -1 : 0;
        int yOffset = pointing == Pointing.DOWN ? 1 : pointing == Pointing.UP ? -1 : 0;
        this.grid.forEach((key, stack) ->
            other.grid.put(key(x(key) + xOffset, y(key) + yOffset), stack));
        other.statsReady = false;
    }

    /** The bounds of what is in the grid. Crafters with nothing in them do not count. */
    public void calcStats() {
        if (this.statsReady) {
            return;
        }
        this.statsReady = true;
        this.minX = Integer.MAX_VALUE;
        this.minY = Integer.MAX_VALUE;
        this.maxX = Integer.MIN_VALUE;
        this.maxY = Integer.MIN_VALUE;
        for (Map.Entry<Long, ItemStack> entry : this.grid.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            long key = entry.getKey();
            this.minX = Math.min(this.minX, x(key));
            this.minY = Math.min(this.minY, y(key));
            this.maxX = Math.max(this.maxX, x(key));
            this.maxY = Math.max(this.maxY, y(key));
        }
        this.width = this.maxX - this.minX + 1;
        this.height = this.maxY - this.minY + 1;
    }

    public boolean onlyEmptyItems() {
        for (ItemStack stack : this.grid.values()) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public void write(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        this.grid.forEach((key, stack) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("x", x(key));
            entry.setInteger("y", y(key));
            entry.setTag("item", stack.writeToNBT(new NBTTagCompound()));
            list.appendTag(entry);
        });
        tag.setTag("Grid", list);
    }

    public static GroupedItems read(NBTTagCompound tag) {
        GroupedItems items = new GroupedItems();
        NBTTagList list = tag.getTagList("Grid", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            items.grid.put(key(entry.getInteger("x"), entry.getInteger("y")),
                new ItemStack(entry.getCompoundTag("item")));
        }
        return items;
    }
}

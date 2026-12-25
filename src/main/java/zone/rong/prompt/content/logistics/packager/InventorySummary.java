/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.BigItemStack;

/**
 * Everything an inventory or a whole network holds, counted per item.
 */
public class InventorySummary {

    public static final InventorySummary EMPTY = new InventorySummary();

    private final Map<Item, List<BigItemStack>> items = new IdentityHashMap<>();

    private List<BigItemStack> stacksByCount;

    private int totalCount;

    public int contributingLinks;

    public void add(InventorySummary summary) {
        summary.items.forEach(($, list) -> list.forEach(this::add));
        this.contributingLinks += summary.contributingLinks;
    }

    public void add(ItemStack stack) {
        this.add(stack, stack.getCount());
    }

    public void add(BigItemStack entry) {
        this.add(entry.stack, entry.count);
    }

    public void add(ItemStack stack, int count) {
        if (count == 0 || stack.isEmpty()) {
            return;
        }
        if (this.totalCount < BigItemStack.INF) {
            this.totalCount += count;
        }
        this.stacksByCount = null;

        List<BigItemStack> stacks = this.items.computeIfAbsent(stack.getItem(),
            $ -> new ArrayList<>());
        for (BigItemStack existing : stacks) {
            if (ItemHandlerHelper.canItemStacksStack(existing.stack, stack)) {
                if (existing.count < BigItemStack.INF) {
                    existing.count += count;
                }
                return;
            }
        }
        ItemStack single = stack.copy();
        single.setCount(1);
        stacks.add(new BigItemStack(single, count));
    }

    public boolean erase(ItemStack stack) {
        List<BigItemStack> stacks = this.items.get(stack.getItem());
        if (stacks == null) {
            return false;
        }
        for (Iterator<BigItemStack> iterator = stacks.iterator(); iterator.hasNext();) {
            BigItemStack existing = iterator.next();
            if (!ItemHandlerHelper.canItemStacksStack(existing.stack, stack)) {
                continue;
            }
            this.totalCount -= existing.count;
            this.stacksByCount = null;
            iterator.remove();
            return true;
        }
        return false;
    }

    public int getCountOf(ItemStack stack) {
        List<BigItemStack> list = this.items.get(stack.getItem());
        if (list == null) {
            return 0;
        }
        for (BigItemStack entry : list) {
            if (ItemHandlerHelper.canItemStacksStack(entry.stack, stack)) {
                return entry.count;
            }
        }
        return 0;
    }

    public int getTotalOfMatching(Predicate<ItemStack> filter) {
        int sum = 0;
        for (List<BigItemStack> list : this.items.values()) {
            for (BigItemStack entry : list) {
                if (filter.test(entry.stack)) {
                    sum += entry.count;
                }
            }
        }
        return sum;
    }

    public List<BigItemStack> getStacks() {
        List<BigItemStack> stacks = new ArrayList<>();
        this.items.forEach(($, list) -> stacks.addAll(list));
        return stacks;
    }

    public List<BigItemStack> getStacksByCount() {
        if (this.stacksByCount == null) {
            this.stacksByCount = this.getStacks();
            this.stacksByCount.sort(BigItemStack.comparator());
        }
        return this.stacksByCount;
    }

    public int getTotalCount() {
        return this.totalCount;
    }

    public boolean isEmpty() {
        return this.items.isEmpty();
    }

    public InventorySummary copy() {
        InventorySummary copy = new InventorySummary();
        this.items.forEach(($, list) -> list.forEach(entry -> copy.add(entry.stack, entry.count)));
        copy.contributingLinks = this.contributingLinks;
        return copy;
    }

    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        for (BigItemStack entry : this.getStacks()) {
            list.appendTag(entry.write());
        }
        return list;
    }

    public static InventorySummary read(NBTTagList list) {
        InventorySummary summary = new InventorySummary();
        for (int index = 0; index < list.tagCount(); index++) {
            summary.add(BigItemStack.read((NBTTagCompound) list.get(index)));
        }
        return summary;
    }
}

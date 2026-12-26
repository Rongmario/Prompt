/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.content.logistics.BigItemStack;

/**
 * A recipe the player is ordering the ingredients of, counted in items made. The order it adds to
 * holds the ingredients themselves.
 */
public class CraftableBigItemStack extends BigItemStack {

    /** The items each cell of the crafting grid accepts, row by row. An empty cell has none. */
    private final List<List<ItemStack>> grid;

    public CraftableBigItemStack(ItemStack result, List<List<ItemStack>> grid) {
        super(result, 0);
        this.grid = grid;
    }

    /** How many items one craft makes. */
    public int getOutputCount() {
        return this.stack.getCount();
    }

    /**
     * Adds the ingredients of one more craft to the order, or nothing at all.
     *
     * @return the cells nothing could be found for, so empty on success
     */
    public List<Integer> addCraft(List<BigItemStack> order, List<BigItemStack> stock,
                                  int typeLimit) {
        List<BigItemStack> grown = copy(order);
        List<Integer> missing = new ArrayList<>();
        for (int cell = 0; cell < this.grid.size(); cell++) {
            if (this.grid.get(cell).isEmpty()) {
                continue;
            }
            // Items already on the order come first, so that it keeps to few kinds.
            BigItemStack entry = this.spare(cell, grown, stock);
            if (entry == null && grown.size() < typeLimit) {
                for (BigItemStack held : stock) {
                    if (find(grown, held.stack) == null && held.count > 0
                        && this.accepts(cell, held.stack)) {
                        grown.add(entry = new BigItemStack(held.stack, 0));
                        break;
                    }
                }
            }
            if (entry == null) {
                missing.add(cell);
            } else {
                entry.count++;
            }
        }
        if (missing.isEmpty()) {
            order.clear();
            order.addAll(grown);
            this.count += this.getOutputCount();
        }
        return missing;
    }

    /** Takes the ingredients of one craft back off the order. */
    public void removeCraft(List<BigItemStack> order) {
        List<ItemStack> pattern = this.take(order);
        if (pattern != null) {
            order.removeIf(entry -> entry.count <= 0);
        }
        this.count = Math.max(0, this.count - this.getOutputCount());
    }

    /**
     * Cuts each recipe back to what the order still holds ingredients for, and drops those left
     * with nothing.
     *
     * @return whether the order is exactly what the recipes use, so that boxes can say how to
     *     craft them
     */
    public static boolean settle(List<BigItemStack> recipes, List<BigItemStack> order) {
        List<BigItemStack> left = copy(order);
        for (Iterator<BigItemStack> iterator = recipes.iterator(); iterator.hasNext();) {
            CraftableBigItemStack recipe = (CraftableBigItemStack) iterator.next();
            int made = 0;
            while (made < recipe.count && recipe.take(left) != null) {
                made += recipe.getOutputCount();
            }
            recipe.count = made;
            if (made == 0) {
                iterator.remove();
            }
        }
        return !recipes.isEmpty() && left.stream().allMatch(entry -> entry.count == 0);
    }

    /** The order as it is sent, with the recipes' patterns when they account for all of it. */
    public static PackageOrderWithCrafts toOrder(List<BigItemStack> recipes,
                                                 List<BigItemStack> order) {
        List<BigItemStack> stacks = new ArrayList<>(order);
        if (!settle(new ArrayList<>(recipes), order)) {
            return PackageOrderWithCrafts.simple(stacks);
        }
        List<PackageOrderWithCrafts.CraftingEntry> crafts = new ArrayList<>();
        List<BigItemStack> left = copy(order);
        for (BigItemStack entry : recipes) {
            CraftableBigItemStack recipe = (CraftableBigItemStack) entry;
            List<ItemStack> last = null;
            int repeats = 0;
            for (int made = 0; made < recipe.count; made += recipe.getOutputCount()) {
                List<ItemStack> pattern = recipe.take(left);
                if (pattern == null) {
                    break;
                }
                if (last != null && !same(last, pattern)) {
                    crafts.add(craft(last, repeats));
                    repeats = 0;
                }
                last = pattern;
                repeats++;
            }
            if (last != null) {
                crafts.add(craft(last, repeats));
            }
        }
        return new PackageOrderWithCrafts(stacks, crafts);
    }

    /** Takes one craft's ingredients out of the pool, or returns null and takes nothing. */
    private @Nullable List<ItemStack> take(List<BigItemStack> pool) {
        List<BigItemStack> taken = new ArrayList<>();
        List<ItemStack> pattern = new ArrayList<>();
        for (int cell = 0; cell < this.grid.size(); cell++) {
            if (this.grid.get(cell).isEmpty()) {
                pattern.add(ItemStack.EMPTY);
                continue;
            }
            BigItemStack found = null;
            for (BigItemStack entry : pool) {
                if (entry.count > 0 && this.accepts(cell, entry.stack)) {
                    found = entry;
                    break;
                }
            }
            if (found == null) {
                taken.forEach(entry -> entry.count++);
                return null;
            }
            found.count--;
            taken.add(found);
            pattern.add(found.stack);
        }
        return pattern;
    }

    private boolean accepts(int cell, ItemStack stack) {
        return this.grid.get(cell).stream()
            .anyMatch(option -> OreDictionary.itemMatches(option, stack, false));
    }

    /** An entry of the order that accepts the cell and has more in stock than is asked for. */
    private @Nullable BigItemStack spare(int cell, List<BigItemStack> order,
                                         List<BigItemStack> stock) {
        for (BigItemStack entry : order) {
            BigItemStack held = find(stock, entry.stack);
            if (held != null && held.count > entry.count && this.accepts(cell, entry.stack)) {
                return entry;
            }
        }
        return null;
    }

    private static @Nullable BigItemStack find(List<BigItemStack> list, ItemStack stack) {
        for (BigItemStack entry : list) {
            if (ItemHandlerHelper.canItemStacksStack(entry.stack, stack)) {
                return entry;
            }
        }
        return null;
    }

    private static List<BigItemStack> copy(List<BigItemStack> list) {
        List<BigItemStack> copies = new ArrayList<>();
        list.forEach(entry -> copies.add(new BigItemStack(entry.stack, entry.count)));
        return copies;
    }

    private static boolean same(List<ItemStack> first, List<ItemStack> second) {
        for (int cell = 0; cell < first.size(); cell++) {
            if (first.get(cell) != second.get(cell)) {
                return false;
            }
        }
        return true;
    }

    private static PackageOrderWithCrafts.CraftingEntry craft(List<ItemStack> pattern, int count) {
        return new PackageOrderWithCrafts.CraftingEntry(pattern.stream()
            .map(stack -> new BigItemStack(stack, stack.isEmpty() ? 0 : 1)).toList(), count);
    }
}

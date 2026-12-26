/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packager.repackager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

/** Gathers the boxes of one order until all have arrived, then packs them again. */
public class PackageRepackageHelper {

    private static final int LIMIT = 1000;

    private final Map<Integer, List<ItemStack>> collected = new HashMap<>();

    public void clear() {
        this.collected.clear();
    }

    /** @return the order id once this box completes it, else -1 */
    public int addPackageFragment(ItemStack box) {
        int orderId = PackageItem.getOrderId(box);
        if (orderId == -1) {
            return -1;
        }
        this.collected.computeIfAbsent(orderId, $ -> new ArrayList<>()).add(box);
        return this.isOrderComplete(orderId) ? orderId : -1;
    }

    /** Every fragment of every link, up to the box marked last of the link marked last. */
    private boolean isOrderComplete(int orderId) {
        boolean finalLinkReached = false;
        links:
        for (int link = 0; link < LIMIT && !finalLinkReached; link++) {
            packages:
            for (int fragment = 0; fragment < LIMIT; fragment++) {
                for (ItemStack box : this.collected.get(orderId)) {
                    if (PackageItem.getLinkIndex(box) != link
                        || PackageItem.getFragmentIndex(box) != fragment) {
                        continue;
                    }
                    finalLinkReached = PackageItem.isFinalLink(box);
                    if (PackageItem.isFinal(box)) {
                        continue links;
                    }
                    continue packages;
                }
                return false;
            }
        }
        return true;
    }

    public List<BigItemStack> repack(int orderId, Random random) {
        List<BigItemStack> exporting = new ArrayList<>();
        String address = "";
        PackageOrderWithCrafts context = null;
        InventorySummary summary = new InventorySummary();

        for (ItemStack box : this.collected.get(orderId)) {
            address = PackageItem.getAddress(box);
            PackageOrderWithCrafts carried = PackageItem.getOrderContext(box);
            if (carried != null && (!carried.isEmpty() || !carried.crafts().isEmpty())) {
                context = carried;
            }
            PackageItem.getContentsAsList(box).forEach(summary::add);
        }

        List<BigItemStack> ordered = new ArrayList<>();
        if (context != null) {
            exporting.addAll(this.repackByRecipe(summary, context, random));
            if (exporting.isEmpty()) {
                context.stacks()
                    .forEach(entry -> ordered.add(new BigItemStack(entry.stack, entry.count)));
            }
        }

        List<ItemStack> outputs = splitIntoStacks(summary.getStacks(), ordered);
        for (int from = 0; from < outputs.size(); from += PackageItem.SLOTS) {
            ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
            for (int slot = 0; slot < PackageItem.SLOTS && from + slot < outputs.size(); slot++) {
                contents.setStackInSlot(slot, outputs.get(from + slot));
            }
            exporting.add(new BigItemStack(PackageItem.containing(contents), 1));
        }

        for (int index = 0; index < exporting.size(); index++) {
            ItemStack box = exporting.get(index).stack;
            PackageItem.addAddress(box, address);
            if (PackageItem.getOrderId(box) == -1) {
                PackageItem.setOrder(box, orderId, 0, true, 0, true,
                    index == exporting.size() - 1 ? context : null);
            }
        }
        return exporting;
    }

    /** Stacks in the order they were asked for, then whatever is left. */
    private static List<ItemStack> splitIntoStacks(List<BigItemStack> items,
                                                   List<BigItemStack> ordered) {
        List<ItemStack> outputs = new ArrayList<>();
        for (BigItemStack wanted : ordered) {
            for (BigItemStack entry : items) {
                if (ItemStack.areItemsEqual(entry.stack, wanted.stack)
                    && ItemStack.areItemStackTagsEqual(entry.stack, wanted.stack)) {
                    take(outputs, entry, wanted.count);
                }
            }
        }
        items.forEach(entry -> take(outputs, entry, entry.count));
        return outputs;
    }

    private static void take(List<ItemStack> outputs, BigItemStack entry, int amount) {
        int remaining = Math.min(amount, entry.count);
        while (remaining > 0) {
            ItemStack stack = entry.stack.copy();
            stack.setCount(Math.min(remaining, stack.getMaxStackSize()));
            remaining -= stack.getCount();
            entry.count -= stack.getCount();
            outputs.add(stack);
        }
    }

    /** One box per craft, laid out as the recipe, for a crafter at the far end. */
    private List<BigItemStack> repackByRecipe(InventorySummary summary,
                                              PackageOrderWithCrafts order, Random random) {
        List<BigItemStack> packages = new ArrayList<>();
        for (CraftingEntry recipe : order.crafts()) {
            int crafts = 0;
            craft:
            for (int craft = 0; craft < recipe.count(); craft++) {
                for (BigItemStack required : recipe.pattern()) {
                    if (required.stack.isEmpty()) {
                        continue;
                    }
                    if (summary.getCountOf(required.stack) <= 0) {
                        break craft;
                    }
                    summary.add(required.stack, -1);
                }
                crafts++;
            }
            if (crafts == 0) {
                continue;
            }

            ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
            for (int slot = 0; slot < Math.min(recipe.pattern().size(), PackageItem.SLOTS); slot++) {
                ItemStack stack = recipe.pattern().get(slot).stack;
                if (!stack.isEmpty()) {
                    ItemStack single = stack.copy();
                    single.setCount(1);
                    contents.setStackInSlot(slot, single);
                }
            }
            ItemStack box = PackageItem.containing(contents);
            PackageItem.setOrder(box, random.nextInt(Integer.MAX_VALUE), 0, true, 0, true,
                PackageOrderWithCrafts.singleRecipe(recipe.pattern()));
            packages.add(new BigItemStack(box, crafts));
        }
        return packages;
    }
}

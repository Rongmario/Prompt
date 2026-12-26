/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import zone.rong.prompt.content.logistics.box.PackageItem;
import java.util.Random;
import org.jspecify.annotations.Nullable;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import zone.rong.prompt.content.logistics.filter.attribute.AttributeMode;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;

import java.util.List;
import net.minecraft.item.ItemStack;

/**
 * The stack in a filter slot, with the list a filter item carries already read out of its NBT.
 */
public class FilterItemStack {

    public static final FilterItemStack EMPTY = new FilterItemStack(ItemStack.EMPTY);

    private final ItemStack filter;

    private FilterItemStack(ItemStack filter) {
        this.filter = filter;
    }

    /** A filter item nobody has set up is matched like any other item. */
    public static FilterItemStack of(ItemStack filter) {
        if (!FilterItem.isFilter(filter) || !filter.hasTagCompound()) {
            return new FilterItemStack(filter);
        }
        if (((FilterItem) filter.getItem()).getKind() == FilterItem.Kind.PACKAGE) {
            return new PackageFilterItemStack(filter);
        }
        if (((FilterItem) filter.getItem()).getKind() != FilterItem.Kind.ATTRIBUTE) {
            return new ListFilterItemStack(filter);
        }
        return FilterItem.hasAttributeSettings(filter)
            ? new AttributeFilterItemStack(filter) : new FilterItemStack(filter);
    }

    private @Nullable FluidStack fluid;
    private boolean fluidExtracted;

    /** Whether the filter lets the fluid by. A plain item stands for the fluid it holds. */
    public boolean test(FluidStack stack, boolean matchNbt) {
        if (this.isEmpty()) {
            return true;
        }
        if (!this.fluidExtracted) {
            this.fluidExtracted = true;
            ItemFluids.Emptied emptied = ItemFluids.empty(this.filter, new Random());
            this.fluid = emptied == null ? null : emptied.fluid();
        }
        return this.fluid != null
            && (matchNbt ? this.fluid.isFluidEqual(stack) : this.fluid.getFluid() == stack.getFluid());
    }

    public ItemStack item() {
        return this.filter;
    }

    public boolean isEmpty() {
        return this.filter.isEmpty();
    }

    public boolean isFilterItem() {
        return FilterItem.isFilter(this.filter);
    }

    public boolean test(ItemStack stack) {
        return this.test(stack, false);
    }

    public boolean test(ItemStack stack, boolean matchNbt) {
        return this.isEmpty() || FilterItem.testDirect(this.filter, stack, matchNbt);
    }

    private static class AttributeFilterItemStack extends FilterItemStack {

        private final List<ItemAttribute.Entry> attributes;

        private final AttributeMode mode;

        private AttributeFilterItemStack(ItemStack filter) {
            super(filter);
            this.attributes = FilterItem.getAttributes(filter);
            this.mode = FilterItem.getAttributeMode(filter);
        }

        @Override
        public boolean test(FluidStack stack, boolean matchNbt) {
            return false;
        }

        @Override
        public boolean test(ItemStack stack, boolean matchNbt) {
            for (ItemAttribute.Entry entry : this.attributes) {
                if (entry.attribute().appliesTo(stack) != entry.inverted()) {
                    if (this.mode != AttributeMode.ALL) {
                        return this.mode == AttributeMode.ANY;
                    }
                } else if (this.mode == AttributeMode.ALL) {
                    return false;
                }
            }
            return this.mode != AttributeMode.ANY;
        }
    }

    private static class PackageFilterItemStack extends FilterItemStack {

        private final String address;

        private PackageFilterItemStack(ItemStack filter) {
            super(filter);
            this.address = FilterItem.getAddress(filter);
        }

        @Override
        public boolean test(FluidStack stack, boolean matchNbt) {
            return false;
        }

        @Override
        public boolean test(ItemStack stack, boolean matchNbt) {
            return PackageItem.isPackage(stack) && PackageItem.matchAddress(stack, this.address);
        }
    }

    private static class ListFilterItemStack extends FilterItemStack {

        private final List<FilterItemStack> containedItems;

        private final boolean respectNbt;

        private final boolean blacklist;

        private ListFilterItemStack(ItemStack filter) {
            super(filter);
            this.containedItems =
                FilterItem.getItems(filter).stream().map(FilterItemStack::of).toList();
            this.respectNbt = FilterItem.respectsNbt(filter);

            // Create lets nothing past an empty list, whichever way it is switched.
            this.blacklist = !this.containedItems.isEmpty() && FilterItem.isBlacklist(filter);
        }

        @Override
        public boolean test(FluidStack stack, boolean matchNbt) {
            for (FilterItemStack contained : this.containedItems) {
                if (contained.test(stack, this.respectNbt)) {
                    return !this.blacklist;
                }
            }
            return this.blacklist;
        }

        @Override
        public boolean test(ItemStack stack, boolean matchNbt) {
            for (FilterItemStack contained : this.containedItems) {
                if (contained.test(stack, this.respectNbt)) {
                    return !this.blacklist;
                }
            }
            return this.blacklist;
        }
    }
}

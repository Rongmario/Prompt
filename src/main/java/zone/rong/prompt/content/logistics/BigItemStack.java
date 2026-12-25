/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics;

import java.util.Comparator;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * An item and a count that may run far past a stack, which is how a network reports what it holds.
 */
public class BigItemStack {

    /** Stands for an endless supply, such as a creative crate. */
    public static final int INF = 1_000_000_000;

    public ItemStack stack;

    public int count;

    public BigItemStack(ItemStack stack) {
        this(stack, 1);
    }

    public BigItemStack(ItemStack stack, int count) {
        this.stack = stack;
        this.count = count;
    }

    public boolean isInfinite() {
        return this.count >= INF;
    }

    public static Comparator<BigItemStack> comparator() {
        return (first, second) -> Integer.compare(second.count, first.count);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Item", this.stack.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Count", this.count);
        return tag;
    }

    public static BigItemStack read(NBTTagCompound tag) {
        return new BigItemStack(new ItemStack(tag.getCompoundTag("Item")),
            tag.getInteger("Count"));
    }
}

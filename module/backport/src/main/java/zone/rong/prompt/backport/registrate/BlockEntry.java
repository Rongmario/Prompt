/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class BlockEntry<T extends Block> extends RegistryEntry<T> {

    BlockEntry(ResourceLocation id, T value) {
        super(id, value);
    }

    public IBlockState getDefaultState() {
        return this.get().getDefaultState();
    }

    public boolean has(IBlockState state) {
        return state.getBlock() == this.get();
    }

    public Item asItem() {
        return Item.getItemFromBlock(this.get());
    }

    public ItemStack asStack() {
        return new ItemStack(this.get());
    }

    public ItemStack asStack(int count) {
        return new ItemStack(this.get(), count);
    }
}

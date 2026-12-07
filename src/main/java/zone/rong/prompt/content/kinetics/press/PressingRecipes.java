/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.press;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * What the press turns into what.
 *
 * <p>Create reads these from datapacks through its recipe system, which Prompt has not ported.
 * Only the recipes whose input and output both exist in 1.12.2 vanilla are here, so the machine
 * works without Prompt having to register items of its own first. See {@code docs/divergences.md}.
 */
public final class PressingRecipes {

    private static final List<Recipe> ALL = new ArrayList<>();

    static {
        add(new ItemStack(Items.REEDS), new ItemStack(Items.PAPER));
        for (int meta : new int[] { 0, 1, 2 }) {
            add(new ItemStack(Blocks.DIRT, 1, meta), new ItemStack(Blocks.GRASS_PATH));
        }
        add(new ItemStack(Blocks.MYCELIUM), new ItemStack(Blocks.GRASS_PATH));
    }

    private PressingRecipes() {}

    public static void add(ItemStack input, ItemStack output) {
        ALL.add(new Recipe(input, output));
    }

    public static @Nullable ItemStack find(ItemStack input) {
        for (Recipe recipe : ALL) {
            if (recipe.matches(input)) {
                return recipe.output.copy();
            }
        }
        return null;
    }

    private record Recipe(ItemStack input, ItemStack output) {

        boolean matches(ItemStack stack) {
            return stack.getItem() == this.input.getItem()
                && (this.input.getMetadata() == OreDictionary.WILDCARD_VALUE
                    || this.input.getMetadata() == stack.getMetadata());
        }
    }
}

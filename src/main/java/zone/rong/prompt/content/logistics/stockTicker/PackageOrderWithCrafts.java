/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.stockTicker;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.logistics.BigItemStack;

/** What was ordered, and the recipe patterns the order was made of. */
public record PackageOrderWithCrafts(List<BigItemStack> stacks, List<CraftingEntry> crafts) {

    /** One recipe pattern and how many times it is to be crafted. */
    public record CraftingEntry(List<BigItemStack> pattern, int count) {}

    public static PackageOrderWithCrafts empty() {
        return new PackageOrderWithCrafts(List.of(), List.of());
    }

    public static PackageOrderWithCrafts simple(List<BigItemStack> stacks) {
        return new PackageOrderWithCrafts(stacks, List.of());
    }

    public static PackageOrderWithCrafts singleRecipe(List<BigItemStack> pattern) {
        return new PackageOrderWithCrafts(List.of(), List.of(new CraftingEntry(pattern, 1)));
    }

    public boolean isEmpty() {
        return this.stacks.isEmpty();
    }

    /** A box can only be laid out into a crafter grid when it was ordered for exactly one recipe. */
    public static boolean hasCraftingInformation(@Nullable PackageOrderWithCrafts context) {
        return context != null && context.crafts.size() == 1;
    }

    public List<BigItemStack> craftingInformation() {
        return this.crafts.get(0).pattern();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Stacks", writeList(this.stacks));
        NBTTagList recipes = new NBTTagList();
        for (CraftingEntry entry : this.crafts) {
            NBTTagCompound recipe = new NBTTagCompound();
            recipe.setTag("Pattern", writeList(entry.pattern()));
            recipe.setInteger("Count", entry.count());
            recipes.appendTag(recipe);
        }
        tag.setTag("Crafts", recipes);
        return tag;
    }

    public static PackageOrderWithCrafts read(NBTTagCompound tag) {
        List<CraftingEntry> crafts = new ArrayList<>();
        NBTTagList recipes = tag.getTagList("Crafts", 10);
        for (int index = 0; index < recipes.tagCount(); index++) {
            NBTTagCompound recipe = recipes.getCompoundTagAt(index);
            crafts.add(new CraftingEntry(readList(recipe.getTagList("Pattern", 10)),
                recipe.getInteger("Count")));
        }
        return new PackageOrderWithCrafts(readList(tag.getTagList("Stacks", 10)), crafts);
    }

    private static NBTTagList writeList(List<BigItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        stacks.forEach(entry -> list.appendTag(entry.write()));
        return list;
    }

    private static List<BigItemStack> readList(NBTTagList list) {
        List<BigItemStack> stacks = new ArrayList<>();
        for (int index = 0; index < list.tagCount(); index++) {
            stacks.add(BigItemStack.read(list.getCompoundTagAt(index)));
        }
        return stacks;
    }
}

/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import zone.rong.prompt.AllItems;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/**
 * Every processing recipe Prompt knows, grouped by the machine that runs it.
 *
 * <p>Create reads these from datapacks. Prompt holds the subset whose inputs and outputs all exist
 * in 1.12.2 vanilla, so the machines work without Create's own items being registered first. See
 * {@code docs/divergences.md}.
 */
public final class ProcessingRecipes {

    public static final ProcessingRecipes PRESSING = new ProcessingRecipes();
    public static final ProcessingRecipes MILLING = new ProcessingRecipes();
    public static final ProcessingRecipes CRUSHING = new ProcessingRecipes();
    public static final ProcessingRecipes MIXING = new ProcessingRecipes();
    public static final ProcessingRecipes COMPACTING = new ProcessingRecipes();
    public static final ProcessingRecipes CUTTING = new ProcessingRecipes();
    public static final ProcessingRecipes SPLASHING = new ProcessingRecipes();
    public static final ProcessingRecipes POLISHING = new ProcessingRecipes();

    static {
        pressing();
        milling();
        crushing();
        compacting();
        cutting();
        splashing();
        polishing();
    }

    private static void polishing() {
        POLISHING.add(new ProcessingRecipe(new ItemStack(AllItems.ROSE_QUARTZ.get()), 0,
            new ProcessingOutput(new ItemStack(AllItems.POLISHED_ROSE_QUARTZ.get()))));
    }

    private final List<ProcessingRecipe> recipes = new ArrayList<>();

    private ProcessingRecipes() {}

    public void add(ProcessingRecipe recipe) {
        this.recipes.add(recipe);
    }

    public List<ProcessingRecipe> all() {
        return this.recipes;
    }

    /**
     * Every recipe this one stack satisfies. The saw cycles through them rather than taking the
     * first, so one log can give planks on one pass and something else on the next.
     */
    public List<ProcessingRecipe> findAll(ItemStack input) {
        List<ProcessingRecipe> found = new ArrayList<>();
        for (ProcessingRecipe recipe : this.recipes) {
            if (recipe.matches(input)) {
                found.add(recipe);
            }
        }
        return found;
    }

    public @Nullable ProcessingRecipe find(ItemStack input) {
        for (ProcessingRecipe recipe : this.recipes) {
            if (recipe.matches(input)) {
                return recipe;
            }
        }
        return null;
    }

    /**
     * The press working on a basin. Create's own set is mostly its alloys and its cakes, so what
     * is left is the handful whose ingredients all exist in 1.12.2.
     */
    /**
     * Create turns every shapeless crafting recipe into a mixing recipe when its config allows it,
     * and that is the only way a 1.12.2 world has mixing recipes at all: Create's own are for its
     * alloys and its fluids. Each ingredient is reduced to the first stack it matches, so an ore
     * dictionary ingredient narrows to one item here. See {@code docs/divergences.md}.
     */
    public static void loadShapelessMixing() {
        if (!MIXING.recipes.isEmpty()) {
            return;
        }

        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            if (!(recipe instanceof ShapelessRecipes) && !(recipe instanceof ShapelessOreRecipe)) {
                continue;
            }
            ItemStack output = recipe.getRecipeOutput();
            if (output.isEmpty()) {
                continue;
            }

            List<ItemStack> inputs = representativeStacks(recipe.getIngredients());
            if (inputs == null || inputs.size() < 2 || inputs.size() > 9 || allTheSameItem(inputs)) {
                continue;
            }

            MIXING.add(new ProcessingRecipe(inputs, Collections.emptyList(),
                Collections.singletonList(new ProcessingOutput(output.copy())), Collections.emptyList(),
                100, false));
        }
    }

    private static @Nullable List<ItemStack> representativeStacks(List<Ingredient> ingredients) {
        List<ItemStack> stacks = new ArrayList<>(ingredients.size());
        for (Ingredient ingredient : ingredients) {
            ItemStack[] matching = ingredient.getMatchingStacks();
            if (matching.length == 0) {
                return null;
            }
            stacks.add(matching[0].copy());
        }
        return stacks;
    }

    /**
     * A recipe of nothing but one repeated item is the press's work, not the mixer's.
     */
    private static boolean allTheSameItem(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack.getItem() != stacks.get(0).getItem()) {
                return false;
            }
        }
        return true;
    }

    /**
     * The saw. Create's own cutting recipes are for its own woods, and it otherwise runs the
     * vanilla stonecutter's recipes, which 1.12.2 has no equivalent of. These mirror what the
     * stonecutter does in later versions, plus the saw's better yield on logs.
     */
    private static void splashing() {
        SPLASHING.add(ProcessingRecipe.builder()
            .require(new ItemStack(Blocks.GRAVEL))
            .output(new ItemStack(Items.FLINT), 0.25F)
            .output(new ItemStack(Items.IRON_NUGGET), 0.1F)
            .build());
        SPLASHING.add(new ProcessingRecipe(new ItemStack(Blocks.ICE), 0,
            new ProcessingOutput(new ItemStack(Blocks.PACKED_ICE))));
        SPLASHING.add(ProcessingRecipe.builder()
            .require(new ItemStack(Blocks.SAND, 1, 0))
            .output(new ItemStack(Items.CLAY_BALL), 0.25F)
            .build());
        SPLASHING.add(ProcessingRecipe.builder()
            .require(new ItemStack(Blocks.SAND, 1, 1))
            .output(new ItemStack(Items.GOLD_NUGGET), 0.1F)
            .output(new ItemStack(Blocks.DEADBUSH), 0.05F)
            .build());
        SPLASHING.add(ProcessingRecipe.builder()
            .require(new ItemStack(Blocks.SOUL_SAND))
            .output(new ItemStack(Items.QUARTZ), 0.25F)
            .output(new ItemStack(Items.GOLD_NUGGET), 0.05F)
            .build());
        SPLASHING.add(new ProcessingRecipe(new ItemStack(Blocks.MAGMA), 0,
            new ProcessingOutput(new ItemStack(Blocks.OBSIDIAN))));

        // Wildcard metadata, so every colour of these washes back to the plain block.
        SPLASHING.add(new ProcessingRecipe(
            new ItemStack(Blocks.STAINED_GLASS, 1, OreDictionary.WILDCARD_VALUE), 0,
            new ProcessingOutput(new ItemStack(Blocks.GLASS))));
        SPLASHING.add(new ProcessingRecipe(
            new ItemStack(Blocks.STAINED_GLASS_PANE, 1, OreDictionary.WILDCARD_VALUE), 0,
            new ProcessingOutput(new ItemStack(Blocks.GLASS_PANE))));
        SPLASHING.add(new ProcessingRecipe(
            new ItemStack(Blocks.WOOL, 1, OreDictionary.WILDCARD_VALUE), 0,
            new ProcessingOutput(new ItemStack(Blocks.WOOL, 1, 0))));
    }

    private static void cutting() {
        for (int meta = 0; meta < 4; meta++) {
            CUTTING.add(new ProcessingRecipe(new ItemStack(Blocks.LOG, 1, meta), 50,
                new ProcessingOutput(new ItemStack(Blocks.PLANKS, 6, meta))));
        }
        for (int meta = 0; meta < 2; meta++) {
            CUTTING.add(new ProcessingRecipe(new ItemStack(Blocks.LOG2, 1, meta), 50,
                new ProcessingOutput(new ItemStack(Blocks.PLANKS, 6, meta + 4))));
        }

        CUTTING.add(new ProcessingRecipe(new ItemStack(Blocks.STONE, 1, 0), 50,
            new ProcessingOutput(new ItemStack(Blocks.STONEBRICK, 1, 0))));
        CUTTING.add(slab(new ItemStack(Blocks.STONEBRICK, 1, 0), 5));
        CUTTING.add(slab(new ItemStack(Blocks.COBBLESTONE), 3));
        CUTTING.add(slab(new ItemStack(Blocks.SANDSTONE, 1, 0), 1));
        CUTTING.add(slab(new ItemStack(Blocks.BRICK_BLOCK), 4));
        CUTTING.add(slab(new ItemStack(Blocks.NETHER_BRICK), 6));
        CUTTING.add(slab(new ItemStack(Blocks.QUARTZ_BLOCK, 1, 0), 7));
    }

    private static ProcessingRecipe slab(ItemStack input, int slabMeta) {
        return new ProcessingRecipe(input, 50,
            new ProcessingOutput(new ItemStack(Blocks.STONE_SLAB, 2, slabMeta)));
    }

    private static void compacting() {
        COMPACTING.add(ProcessingRecipe.builder()
            .require(new ItemStack(Blocks.SNOW, 9))
            .output(new ItemStack(Blocks.ICE))
            .duration(100)
            .build());
        COMPACTING.add(stoneFromFlint(new ItemStack(Blocks.GRAVEL), new ItemStack(Blocks.STONE, 1, 5)));
        COMPACTING.add(stoneFromFlint(new ItemStack(Blocks.SAND, 1, 1), new ItemStack(Blocks.STONE, 1, 1)));
    }

    private static ProcessingRecipe stoneFromFlint(ItemStack filler, ItemStack result) {
        return ProcessingRecipe.builder()
            .require(new ItemStack(Items.FLINT, 2))
            .require(filler)
            .require(new FluidStack(FluidRegistry.LAVA, 100))
            .output(result)
            .duration(100)
            .build();
    }

    private static void pressing() {
        PRESSING.add(new ProcessingRecipe(new ItemStack(Items.REEDS), 0,
            new ProcessingOutput(new ItemStack(Items.PAPER))));
        for (int meta : new int[] { 0, 1, 2 }) {
            PRESSING.add(new ProcessingRecipe(new ItemStack(Blocks.DIRT, 1, meta), 0,
                new ProcessingOutput(new ItemStack(Blocks.GRASS_PATH))));
        }
        PRESSING.add(new ProcessingRecipe(new ItemStack(Blocks.MYCELIUM), 0,
            new ProcessingOutput(new ItemStack(Blocks.GRASS_PATH))));
    }

    private static void milling() {
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.COBBLESTONE), 250,
            new ProcessingOutput(new ItemStack(Blocks.GRAVEL))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.GRAVEL), 250,
            new ProcessingOutput(new ItemStack(Items.FLINT))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.SANDSTONE, 1, 0), 150,
            new ProcessingOutput(new ItemStack(Blocks.SAND, 1, 0))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.CLAY), 50,
            new ProcessingOutput(new ItemStack(Items.CLAY_BALL, 4))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.HARDENED_CLAY), 200,
            new ProcessingOutput(new ItemStack(Blocks.SAND, 1, 1))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Items.SADDLE), 200,
            new ProcessingOutput(new ItemStack(Items.LEATHER, 2)),
            new ProcessingOutput(new ItemStack(Items.LEATHER, 2), 0.5F)));
        MILLING.add(new ProcessingRecipe(new ItemStack(Items.REEDS), 50,
            new ProcessingOutput(new ItemStack(Items.SUGAR, 2)),
            new ProcessingOutput(new ItemStack(Items.SUGAR), 0.1F)));
        MILLING.add(new ProcessingRecipe(new ItemStack(Items.BONE), 100,
            new ProcessingOutput(dye(EnumDyeColor.WHITE, 3)),
            new ProcessingOutput(dye(EnumDyeColor.WHITE, 3), 0.25F)));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.CACTUS), 50,
            new ProcessingOutput(dye(EnumDyeColor.GREEN, 2)),
            new ProcessingOutput(dye(EnumDyeColor.GREEN, 1), 0.1F)));

        // The stone variants: andesite back to cobble, granite and diorite to sand and quartz.
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.STONE, 1, 5), 200,
            new ProcessingOutput(new ItemStack(Blocks.COBBLESTONE))));
        MILLING.add(new ProcessingRecipe(new ItemStack(Blocks.STONE, 1, 1), 200,
            new ProcessingOutput(new ItemStack(Blocks.SAND, 1, 1))));

        // Coal and charcoal share an item, told apart by metadata, so each gets its own recipe.
        MILLING.add(new ProcessingRecipe(new ItemStack(Items.COAL, 1, 0), 100,
            new ProcessingOutput(dye(EnumDyeColor.BLACK, 2)),
            new ProcessingOutput(dye(EnumDyeColor.GRAY, 1), 0.1F)));
        MILLING.add(new ProcessingRecipe(new ItemStack(Items.COAL, 1, 1), 100,
            new ProcessingOutput(dye(EnumDyeColor.BLACK, 1)),
            new ProcessingOutput(dye(EnumDyeColor.GRAY, 2), 0.1F)));

        flowerMilling();
    }

    /**
     * 1.12.2 keeps the flowers on two blocks told apart by metadata, and every dye on one item.
     */
    private static void flowerMilling() {
        flower(Blocks.YELLOW_FLOWER, 0, EnumDyeColor.YELLOW, EnumDyeColor.YELLOW, 0.05F);
        flower(Blocks.RED_FLOWER, 0, EnumDyeColor.RED, EnumDyeColor.GREEN, 0.05F);
        flower(Blocks.RED_FLOWER, 1, EnumDyeColor.LIGHT_BLUE, EnumDyeColor.SILVER, 0.05F);
        flower(Blocks.RED_FLOWER, 2, EnumDyeColor.MAGENTA, EnumDyeColor.PURPLE, 0.1F);
        flower(Blocks.RED_FLOWER, 3, EnumDyeColor.SILVER, EnumDyeColor.WHITE, 0.1F);
        flower(Blocks.RED_FLOWER, 4, EnumDyeColor.RED, EnumDyeColor.LIME, 0.1F);
        flower(Blocks.RED_FLOWER, 5, EnumDyeColor.ORANGE, EnumDyeColor.LIME, 0.1F);
        flower(Blocks.RED_FLOWER, 6, EnumDyeColor.WHITE, EnumDyeColor.LIME, 0.1F);
        flower(Blocks.RED_FLOWER, 7, EnumDyeColor.PINK, EnumDyeColor.LIME, 0.1F);
        flower(Blocks.RED_FLOWER, 8, EnumDyeColor.SILVER, EnumDyeColor.WHITE, 0.2F);
    }

    private static void flower(net.minecraft.block.Block flower, int meta, EnumDyeColor main,
                               EnumDyeColor bonus, float bonusChance) {
        MILLING.add(new ProcessingRecipe(new ItemStack(flower, 1, meta), 50,
            new ProcessingOutput(dye(main, 2)),
            new ProcessingOutput(dye(bonus, 1), bonusChance)));
    }

    private static void crushing() {
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Blocks.GRAVEL), 250,
            new ProcessingOutput(new ItemStack(Blocks.SAND, 1, 0)),
            new ProcessingOutput(new ItemStack(Items.FLINT), 0.1F),
            new ProcessingOutput(new ItemStack(Items.CLAY_BALL), 0.05F)));
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Items.BLAZE_ROD), 100,
            new ProcessingOutput(new ItemStack(Items.BLAZE_POWDER, 3)),
            new ProcessingOutput(new ItemStack(Items.BLAZE_POWDER, 3), 0.25F)));
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Blocks.GLOWSTONE), 150,
            new ProcessingOutput(new ItemStack(Items.GLOWSTONE_DUST, 3)),
            new ProcessingOutput(new ItemStack(Items.GLOWSTONE_DUST), 0.5F)));
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Blocks.STONE, 1, 3), 350,
            new ProcessingOutput(new ItemStack(Items.QUARTZ), 0.25F)));
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Items.PRISMARINE_CRYSTALS), 150,
            new ProcessingOutput(new ItemStack(Items.QUARTZ)),
            new ProcessingOutput(new ItemStack(Items.QUARTZ, 2), 0.5F),
            new ProcessingOutput(new ItemStack(Items.GLOWSTONE_DUST, 2), 0.1F)));
        CRUSHING.add(new ProcessingRecipe(new ItemStack(Blocks.NETHER_WART_BLOCK), 150,
            new ProcessingOutput(new ItemStack(Items.NETHER_WART), 0.25F)));

        horseArmour(Items.IRON_HORSE_ARMOR, new ItemStack(Items.IRON_INGOT, 2));
        horseArmour(Items.GOLDEN_HORSE_ARMOR, new ItemStack(Items.GOLD_INGOT, 2));
        horseArmour(Items.DIAMOND_HORSE_ARMOR, new ItemStack(Items.DIAMOND));
    }

    private static void horseArmour(Item armour, ItemStack main) {
        CRUSHING.add(new ProcessingRecipe(new ItemStack(armour), 200,
            new ProcessingOutput(main),
            new ProcessingOutput(new ItemStack(Items.LEATHER), 0.5F),
            new ProcessingOutput(main.copy(), 0.5F),
            new ProcessingOutput(new ItemStack(Items.STRING, 2), 0.25F)));
    }

    private static ItemStack dye(EnumDyeColor color, int count) {
        return new ItemStack(Items.DYE, count, color.getDyeDamage());
    }
}

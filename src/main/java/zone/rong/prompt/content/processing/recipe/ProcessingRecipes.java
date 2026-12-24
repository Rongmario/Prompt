/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;

/**
 * Every processing recipe, grouped by the machine that runs it.
 *
 * <p>Prompt's own come from this class and from the files {@link ProcessingRecipeLoader} reads.
 * Another mod can add to a group or take a recipe out by its name at any time.
 */
public final class ProcessingRecipes {

    private static final Map<ResourceLocation, ProcessingRecipes> TYPES = new LinkedHashMap<>();

    public static final ProcessingRecipes PRESSING = new ProcessingRecipes("pressing", 1, 2);
    public static final ProcessingRecipes MILLING = new ProcessingRecipes("milling", 1, 4).timed();
    public static final ProcessingRecipes CRUSHING = new ProcessingRecipes("crushing", 1, 7).timed();
    public static final ProcessingRecipes MIXING = basin("mixing");
    public static final ProcessingRecipes COMPACTING = basin("compacting");
    public static final ProcessingRecipes CUTTING = new ProcessingRecipes("cutting", 1, 4).timed();
    public static final ProcessingRecipes SPLASHING = new ProcessingRecipes("splashing", 1, 12);
    public static final ProcessingRecipes HAUNTING = new ProcessingRecipes("haunting", 1, 12);
    public static final ProcessingRecipes POLISHING = new ProcessingRecipes("sandpaper_polishing", 1, 1);
    public static final ProcessingRecipes FILLING = new ProcessingRecipes("filling", 1, 1).fluids(1, 0);
    public static final ProcessingRecipes EMPTYING = new ProcessingRecipes("emptying", 1, 1).fluids(0, 1);

    /** The item worked on comes first and the one applied to it second. */
    public static final ProcessingRecipes DEPLOYING = new ProcessingRecipes("deploying", 2, 4);
    public static final ProcessingRecipes ITEM_APPLICATION =
        new ProcessingRecipes("item_application", 2, 4);

    /** Holds nothing but {@link SequencedAssemblyRecipe}. */
    public static final ProcessingRecipes SEQUENCED_ASSEMBLY =
        new ProcessingRecipes("sequenced_assembly", 1, Integer.MAX_VALUE);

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
    private final ResourceLocation name;
    private final int itemInputs;
    private final int itemOutputs;

    private int fluidInputs;
    private int fluidOutputs;
    private boolean timed;
    private boolean basin;

    private ProcessingRecipes(String name, int itemInputs, int itemOutputs) {
        this.name = new ResourceLocation(Prompt.NAMESPACE, name);
        this.itemInputs = itemInputs;
        this.itemOutputs = itemOutputs;
        TYPES.put(this.name, this);
    }

    /** A basin takes up to its limits, in any mix, and is the only place that can be heated. */
    private static ProcessingRecipes basin(String name) {
        ProcessingRecipes type = new ProcessingRecipes(name, 64, 4).fluids(2, 2).timed();
        type.basin = true;
        return type;
    }

    private ProcessingRecipes fluids(int inputs, int outputs) {
        this.fluidInputs = inputs;
        this.fluidOutputs = outputs;
        return this;
    }

    private ProcessingRecipes timed() {
        this.timed = true;
        return this;
    }

    public static @Nullable ProcessingRecipes byName(ResourceLocation name) {
        return TYPES.get(name);
    }

    /** The recipe of that name, whichever machine it is for. */
    public static @Nullable ProcessingRecipe get(ResourceLocation id) {
        for (ProcessingRecipes type : TYPES.values()) {
            for (ProcessingRecipe recipe : type.recipes) {
                if (id.equals(recipe.id)) {
                    return recipe;
                }
            }
        }
        return null;
    }

    /** Takes out the recipe of that name, whichever machine it is for. */
    public static boolean remove(ResourceLocation id) {
        boolean removed = false;
        for (ProcessingRecipes type : TYPES.values()) {
            removed |= type.recipes.removeIf(recipe -> id.equals(recipe.id));
        }
        return removed;
    }

    /**
     * Adds a recipe under a name of its own. That is the machine's and then the ingredient's, as in
     * {@code create:pressing/reeds}, or the result's for a basin. Metadata follows when there is
     * any, and a number when the name is taken.
     */
    public void add(ProcessingRecipe recipe) {
        this.validate(recipe);
        ItemStack stack = ItemStack.EMPTY;
        if (!this.basin) {
            ItemStack[] inputs = recipe.getItemIngredients().get(0).getMatchingStacks();
            stack = inputs.length == 0 ? stack : inputs[0];
        } else if (!recipe.getResults().isEmpty()) {
            stack = recipe.getResults().get(0).stack();
        }
        String path = this.name.getPath() + "/" + (stack.isEmpty() ? "recipe"
            : stack.getItem().getRegistryName().getPath()
                + (stack.getMetadata() == 0 ? "" : "_" + stack.getMetadata()));

        ResourceLocation id = new ResourceLocation(this.name.getNamespace(), path);
        for (int copy = 2; get(id) != null; copy++) {
            id = new ResourceLocation(this.name.getNamespace(), path + "_" + copy);
        }
        this.add(id, recipe);
    }

    /** Adds a recipe in place of any other of that name. */
    public void add(ResourceLocation id, ProcessingRecipe recipe) {
        this.validate(recipe);
        remove(id);
        recipe.id = id;
        this.recipes.add(recipe);
    }

    void validate(ProcessingRecipe recipe) {
        int itemInputs = recipe.getItemIngredients().size();
        int fluidInputs = recipe.getFluidIngredients().size();
        int fluidOutputs = recipe.getFluidResults().size();
        boolean fits = this.basin
            ? itemInputs <= this.itemInputs && fluidInputs <= this.fluidInputs
                && fluidOutputs <= this.fluidOutputs && itemInputs + fluidInputs > 0
            : itemInputs == this.itemInputs && fluidInputs == this.fluidInputs
                && fluidOutputs == this.fluidOutputs;
        if (!fits || recipe.getResults().size() > this.itemOutputs) {
            throw new IllegalArgumentException(this + " cannot turn " + itemInputs + " items and "
                + fluidInputs + " fluids into " + recipe.getResults().size() + " items and "
                + fluidOutputs + " fluids");
        }
        if (recipe.getProcessingDuration() > 0 && !this.timed) {
            throw new IllegalArgumentException(this + " takes no processing time");
        }
        if (recipe.getRequiredHeat() != HeatCondition.NONE && !this.basin) {
            throw new IllegalArgumentException(this + " takes no heat requirement");
        }
    }

    @Override
    public String toString() {
        return this.name.toString();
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
     * Create turns every shapeless crafting recipe into a mixing recipe when its config allows it.
     * Each goes by the crafting recipe's name under {@code shapeless/}, since a mod may well have a
     * processing recipe of the plain name.
     */
    public static void loadShapelessMixing() {
        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            if (!(recipe instanceof ShapelessRecipes) && !(recipe instanceof ShapelessOreRecipe)) {
                continue;
            }
            ItemStack output = recipe.getRecipeOutput();
            List<Ingredient> inputs = recipe.getIngredients();
            if (output.isEmpty() || inputs.size() < 2 || inputs.size() > 9 || !canMix(inputs)) {
                continue;
            }

            ProcessingRecipe.Builder mixing = ProcessingRecipe.builder().output(output.copy());
            inputs.forEach(mixing::require);
            ProcessingRecipe converted = mixing.build();
            ResourceLocation id = recipe.getRegistryName();
            converted.id = new ResourceLocation(id.getNamespace(), "shapeless/" + id.getPath());
            MIXING.recipes.add(converted);
        }
    }

    /**
     * Every ingredient has to exist. A recipe of nothing but one repeated item is the press's work,
     * not the mixer's.
     */
    private static boolean canMix(List<Ingredient> ingredients) {
        Item first = null;
        boolean mixed = false;
        for (Ingredient ingredient : ingredients) {
            ItemStack[] matching = ingredient.getMatchingStacks();
            if (matching.length == 0) {
                return false;
            }
            first = first == null ? matching[0].getItem() : first;
            mixed |= matching[0].getItem() != first;
        }
        return mixed;
    }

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

    /**
     * The saw. Create's own cutting recipes are for its own woods, and it otherwise runs the
     * vanilla stonecutter's recipes, which 1.12.2 has no equivalent of. These mirror what the
     * stonecutter does in later versions, plus the saw's better yield on logs.
     */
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

    /**
     * The press working on a basin. Create's own set is mostly its alloys and its cakes, so what
     * is left is the handful whose ingredients all exist in 1.12.2.
     */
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

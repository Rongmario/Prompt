/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.item.Item;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fluids.Fluid;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import zone.rong.prompt.Prompt;

/**
 * Every processing recipe, grouped by the machine that runs it.
 *
 * <p>Prompt's own come from the files {@link ProcessingRecipeLoader} reads. Another mod can add to a
 * group or take a recipe out by its name at any time.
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

    private final List<ProcessingRecipe> recipes = new ArrayList<>();
    private final ResourceLocation name;
    private final int itemInputs;
    private final int itemOutputs;

    private int fluidInputs;
    private int fluidOutputs;
    private boolean timed;
    private boolean basin;

    private ProcessingRecipes(String name, int itemInputs, int itemOutputs) {
        this.name = new ResourceLocation(Prompt.ID, name);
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
     * {@code prompt:pressing/reeds}, or the result's for a basin. Metadata follows when there is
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
     * first, so one log can give planks on one pass and something else on the next. The next step of
     * a sequenced assembly comes ahead of the machine's own recipes.
     */
    public List<ProcessingRecipe> findAll(ItemStack input) {
        List<ProcessingRecipe> found = SequencedAssemblyRecipe.nextSteps(this, input);
        for (ProcessingRecipe recipe : this.recipes) {
            if (recipe.matches(input)) {
                found.add(recipe);
            }
        }
        return found;
    }

    public @Nullable ProcessingRecipe find(ItemStack input) {
        List<ProcessingRecipe> found = this.findAll(input);
        return found.isEmpty() ? null : found.get(0);
    }

    /** The recipe for applying one item to another. */
    public @Nullable ProcessingRecipe find(ItemStack input, ItemStack applied) {
        for (ProcessingRecipe recipe : this.findAll(input)) {
            if (recipe.getItemIngredients().get(1).apply(applied)) {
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
     * Create lets the press pack any crafting recipe that fills a two by two or three by three
     * square with one ingredient. Each goes by the crafting recipe's name under {@code compacting/}.
     */
    public static void loadSquareCompacting() {
        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            ItemStack output = recipe.getRecipeOutput();
            List<Ingredient> inputs = recipe.getIngredients();
            if (output.isEmpty() || inputs.size() != 4 && inputs.size() != 9 || !isUniform(inputs)) {
                continue;
            }

            ProcessingRecipe.Builder packing = ProcessingRecipe.builder().output(output.copy());
            inputs.forEach(packing::require);
            ProcessingRecipe converted = packing.build();
            ResourceLocation id = recipe.getRegistryName();
            converted.id = new ResourceLocation(id.getNamespace(), "compacting/" + id.getPath());
            COMPACTING.recipes.add(converted);
        }
    }

    /**
     * Every brewing step as a heated mixing recipe on a bucket of potion, as Create does. Asks the
     * brewing registry, so recipes other mods add to the stand come along.
     */
    public static void loadBrewing() {
        List<ItemStack> ingredients = new ArrayList<>();
        NonNullList<ItemStack> variants = NonNullList.create();
        for (Item item : ForgeRegistries.ITEMS) {
            item.getSubItems(CreativeTabs.SEARCH, variants);
        }
        for (ItemStack variant : variants) {
            if (BrewingRecipeRegistry.isValidIngredient(variant)) {
                ingredients.add(variant);
            }
        }

        int count = 0;
        for (PotionFluid.Bottle bottle : PotionFluid.Bottle.values()) {
            for (PotionType type : ForgeRegistries.POTION_TYPES) {
                ItemStack input = PotionUtils.addPotionToItemStack(new ItemStack(bottle.item), type);
                for (ItemStack ingredient : ingredients) {
                    ItemStack output = BrewingRecipeRegistry.getOutput(input, ingredient);
                    if (output.isEmpty() || !PotionFluid.isPotion(output)) {
                        continue;
                    }
                    ProcessingRecipe brewing = ProcessingRecipe.builder()
                        .require(Ingredient.fromStacks(ingredient))
                        .require(new FluidIngredient(PotionFluid.of(input, Fluid.BUCKET_VOLUME)))
                        .output(PotionFluid.of(output, Fluid.BUCKET_VOLUME))
                        .requiresHeat(HeatCondition.HEATED)
                        .build();
                    brewing.id = new ResourceLocation(Prompt.ID, "potion_mixing/" + count++);
                    MIXING.recipes.add(brewing);
                }
            }
        }
    }

    private static boolean isUniform(List<Ingredient> ingredients) {
        ItemStack[] first = ingredients.get(0).getMatchingStacks();
        if (first.length == 0) {
            return false;
        }
        for (Ingredient ingredient : ingredients) {
            ItemStack[] matching = ingredient.getMatchingStacks();
            if (matching.length != first.length || !ItemStack.areItemStacksEqual(matching[0], first[0])) {
                return false;
            }
        }
        return true;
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
}

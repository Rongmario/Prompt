/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import zone.rong.prompt.backport.registrate.BlockEntry;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.EnumDyeColor;
import zone.rong.prompt.client.RedstoneRequesterScreen;
import zone.rong.prompt.client.LinkedControllerScreen;
import zone.rong.prompt.client.FactoryPanelSetItemScreen;
import zone.rong.prompt.client.BlueprintScreen;
import mezz.jei.api.recipe.VanillaRecipeCategoryUid;
import zone.rong.prompt.client.AttributeFilterScreen;
import zone.rong.prompt.client.FilterScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.ingredients.IIngredientBlacklist;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.compat.jei.category.BasinCategory;
import zone.rong.prompt.compat.jei.category.CrushingCategory;
import zone.rong.prompt.compat.jei.category.DeployingCategory;
import zone.rong.prompt.compat.jei.category.FanCategory;
import zone.rong.prompt.compat.jei.category.ItemApplicationCategory;
import zone.rong.prompt.compat.jei.category.ItemDrainCategory;
import zone.rong.prompt.compat.jei.category.MechanicalCraftingCategory;
import zone.rong.prompt.compat.jei.category.MillingCategory;
import zone.rong.prompt.compat.jei.category.PolishingCategory;
import zone.rong.prompt.compat.jei.category.PressingCategory;
import zone.rong.prompt.compat.jei.category.PromptRecipeCategory;
import zone.rong.prompt.compat.jei.category.SawingCategory;
import zone.rong.prompt.compat.jei.category.SequencedAssemblyCategory;
import zone.rong.prompt.compat.jei.category.SpoutCategory;
import zone.rong.prompt.content.kinetics.crafter.RecipeGridHandler;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyItem;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyRecipe;

/** Shows what every machine makes in HEI. Only HEI loads this class. */
@JEIPlugin
public final class PromptJei implements IModPlugin {

    public static @Nullable IJeiRuntime runtime;

    private final List<Page<?>> pages = new ArrayList<>();

    private record Page<R>(PromptRecipeCategory<R> category,
                           Function<IModRegistry, ? extends Iterable<? extends R>> recipes,
                           ItemStack... catalysts) {

        private void register(IModRegistry registry) {
            List<PromptRecipeCategory.Wrapper<R>> wrappers = new ArrayList<>();
            this.recipes.apply(registry).forEach(recipe -> {
                PromptRecipeCategory.Wrapper<R> wrapper = this.category.wrap(recipe);
                if (wrapper != null) {
                    wrappers.add(wrapper);
                }
            });
            registry.addRecipes(wrappers, this.category.getUid());
            for (ItemStack catalyst : this.catalysts) {
                registry.addRecipeCatalyst(catalyst, this.category.getUid());
            }
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        IGuiHelper gui = registry.getJeiHelpers().getGuiHelper();
        ItemStack millstone = AllBlocks.MILLSTONE.asStack();
        ItemStack crushingWheel = AllBlocks.CRUSHING_WHEEL.asStack();
        ItemStack press = AllBlocks.MECHANICAL_PRESS.asStack();
        ItemStack mixer = AllBlocks.MECHANICAL_MIXER.asStack();
        ItemStack basin = AllBlocks.BASIN.asStack();
        ItemStack saw = AllBlocks.MECHANICAL_SAW.asStack();
        ItemStack deployer = AllBlocks.DEPLOYER.asStack();
        ItemStack spout = AllBlocks.SPOUT.asStack();
        ItemStack drain = AllBlocks.ITEM_DRAIN.asStack();
        ItemStack crafter = AllBlocks.MECHANICAL_CRAFTER.asStack();
        ItemStack sandPaper = AllItems.SAND_PAPER.asStack();
        ItemStack propeller = AllItems.PROPELLER.asStack();
        ItemStack waterBucket = new ItemStack(Items.WATER_BUCKET);

        this.pages.clear();
        this.pages.add(new Page<>(new MillingCategory(gui, icon(millstone, AllItems.WHEAT_FLOUR.asStack())),
            jei -> ProcessingRecipes.MILLING.all(), millstone));
        this.pages.add(new Page<>(
            new CrushingCategory(gui, icon(crushingWheel, AllItems.CRUSHED_GOLD.asStack())),
            jei -> crushing(), crushingWheel));
        this.pages.add(new Page<>(new PressingCategory(gui, icon(press, AllItems.IRON_SHEET.asStack())),
            jei -> ProcessingRecipes.PRESSING.all(), press));
        this.pages.add(new Page<>(new FanCategory(gui, icon(propeller, waterBucket), false),
            jei -> ProcessingRecipes.SPLASHING.all(), fan("fan_washing")));
        this.pages.add(new Page<>(
            new FanCategory(gui, icon(propeller, AllItems.EMPTY_BLAZE_BURNER.asStack()), true),
            jei -> ProcessingRecipes.HAUNTING.all(), fan("fan_haunting")));
        this.pages.add(new Page<>(
            new BasinCategory(gui, icon(mixer, basin), BasinCategory.Kind.MIXING),
            jei -> mixing(false), mixer, basin));
        this.pages.add(new Page<>(new BasinCategory(gui, icon(mixer, new ItemStack(Blocks.CRAFTING_TABLE)),
            BasinCategory.Kind.AUTOMATIC_SHAPELESS), jei -> mixing(true), mixer, basin));
        this.pages.add(new Page<>(
            new BasinCategory(gui, icon(press, basin), BasinCategory.Kind.PACKING),
            jei -> ProcessingRecipes.COMPACTING.all(), press, basin));
        this.pages.add(new Page<>(new SawingCategory(gui, icon(saw, new ItemStack(Blocks.LOG))),
            jei -> ProcessingRecipes.CUTTING.all(), saw));
        this.pages.add(new Page<>(new PolishingCategory(gui, gui.createDrawableIngredient(sandPaper)),
            jei -> ProcessingRecipes.POLISHING.all(), sandPaper, AllItems.RED_SAND_PAPER.asStack()));
        this.pages.add(new Page<>(
            new ItemApplicationCategory(gui, gui.createDrawableIngredient(AllItems.BRASS_HAND.asStack())),
            jei -> ProcessingRecipes.ITEM_APPLICATION.all()));
        this.pages.add(new Page<>(new DeployingCategory(gui, gui.createDrawableIngredient(deployer)),
            jei -> DeployingCategory.recipes(), deployer, AllBlocks.DEPOT.asStack(),
            AllItems.BELT_CONNECTOR.asStack()));
        this.pages.add(new Page<>(new SpoutCategory(gui, icon(spout, waterBucket)),
            jei -> SpoutCategory.recipes(jei.getIngredientRegistry()), spout));
        this.pages.add(new Page<>(new ItemDrainCategory(gui, icon(drain, waterBucket)),
            jei -> ItemDrainCategory.recipes(jei.getIngredientRegistry()), drain));
        this.pages.add(new Page<>(new MechanicalCraftingCategory(gui, gui.createDrawableIngredient(crafter)),
            jei -> RecipeGridHandler.RECIPES.values(), crafter));
        this.pages.add(new Page<>(new SequencedAssemblyCategory(gui,
            gui.createDrawableIngredient(AllItems.PRECISION_MECHANISM.asStack())),
            jei -> ProcessingRecipes.SEQUENCED_ASSEMBLY.all().stream()
                .map(SequencedAssemblyRecipe.class::cast).toList()));

        this.pages.forEach(page -> registry.addRecipeCategories(page.category));
    }

    @Override
    public void register(IModRegistry registry) {
        this.pages.forEach(page -> page.register(registry));
        GhostTargets.register(registry, FilterScreen.class);
        GhostTargets.register(registry, AttributeFilterScreen.class);
        GhostTargets.register(registry, BlueprintScreen.class);
        GhostTargets.register(registry, LinkedControllerScreen.class);
        GhostTargets.register(registry, RedstoneRequesterScreen.class);
        GhostTargets.register(registry, FactoryPanelSetItemScreen.class);
        registry.addAdvancedGuiHandlers(new ScreenAreas());
        registry.getRecipeTransferRegistry().addRecipeTransferHandler(new BlueprintTransferHandler(),
            VanillaRecipeCategoryUid.CRAFTING);
        registry.getRecipeTransferRegistry().addRecipeTransferHandler(
            new StockKeeperTransferHandler(
                registry.getJeiHelpers().recipeTransferHandlerHelper()),
            VanillaRecipeCategoryUid.CRAFTING);
        registry.addRecipes(toolboxDyeing(), VanillaRecipeCategoryUid.CRAFTING);
        hide(registry.getJeiHelpers().getIngredientBlacklist());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** The dyeing recipe reads the grid for its result, so HEI is handed one case for each colour. */
    private static List<IRecipe> toolboxDyeing() {
        String[] dyes = { "dyeWhite", "dyeOrange", "dyeMagenta", "dyeLightBlue", "dyeYellow", "dyeLime", "dyePink",
            "dyeGray", "dyeLightGray", "dyeCyan", "dyePurple", "dyeBlue", "dyeBrown", "dyeGreen", "dyeRed",
            "dyeBlack" };
        List<IRecipe> recipes = new ArrayList<>();
        for (EnumDyeColor color : EnumDyeColor.values()) {
            ItemStack dyed = AllBlocks.toolbox(color).asStack();
            Ingredient others = Ingredient.fromStacks(AllBlocks.allToolboxes().stream()
                .map(BlockEntry::asStack)
                .filter(stack -> stack.getItem() != dyed.getItem())
                .toArray(ItemStack[]::new));
            recipes.add(new ShapelessOreRecipe(null, dyed, others, dyes[color.ordinal()])
                .setRegistryName(Prompt.ID, "toolbox_dyeing_" + color.getName()));
        }
        return recipes;
    }

    /** What Create leaves out of its creative tab. */
    private static void hide(IIngredientBlacklist blacklist) {
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof SequencedAssemblyItem) {
                blacklist.addIngredientToBlacklist(new ItemStack(item));
            }
        }
        for (ItemStack stack : List.of(AllItems.CHROMATIC_COMPOUND.asStack(), AllItems.SHADOW_STEEL.asStack(),
            AllItems.REFINED_RADIANCE.asStack(), AllItems.SCHEMATIC.asStack(),
            AllItems.SHOPPING_LIST.asStack())) {
            blacklist.addIngredientToBlacklist(stack);
        }
        hideWithout("ingotOsmium", AllItems.CRUSHED_OSMIUM.asStack(), blacklist);
        hideWithout("ingotPlatinum", AllItems.CRUSHED_PLATINUM.asStack(), blacklist);
        hideWithout("ingotSilver", AllItems.CRUSHED_SILVER.asStack(), blacklist);
        hideWithout("ingotTin", AllItems.CRUSHED_TIN.asStack(), blacklist);
        hideWithout("ingotLead", AllItems.CRUSHED_LEAD.asStack(), blacklist);
        hideWithout("ingotQuicksilver", AllItems.CRUSHED_QUICKSILVER.asStack(), blacklist);
        hideWithout("ingotAluminum", AllItems.CRUSHED_ALUMINUM.asStack(), blacklist);
        hideWithout("ingotUranium", AllItems.CRUSHED_URANIUM.asStack(), blacklist);
        hideWithout("ingotNickel", AllItems.CRUSHED_NICKEL.asStack(), blacklist);
    }

    /** A crushed ore of a metal that no mod here has. */
    private static void hideWithout(String ingot, ItemStack crushed, IIngredientBlacklist blacklist) {
        if (OreDictionary.getOres(ingot, false).isEmpty()) {
            blacklist.addIngredientToBlacklist(crushed);
        }
    }

    /** Crushing wheels also do the millstone's work wherever they have no recipe of their own. */
    private static List<ProcessingRecipe> crushing() {
        List<ProcessingRecipe> recipes = new ArrayList<>(ProcessingRecipes.CRUSHING.all());
        for (ProcessingRecipe milling : ProcessingRecipes.MILLING.all()) {
            ItemStack[] inputs = milling.getItemIngredients().get(0).getMatchingStacks();
            if (inputs.length > 0 && ProcessingRecipes.CRUSHING.find(inputs[0]) == null) {
                recipes.add(milling);
            }
        }
        return recipes;
    }

    private static List<ProcessingRecipe> mixing(boolean shapeless) {
        return ProcessingRecipes.MIXING.all().stream()
            .filter(recipe -> recipe.getId().getPath().startsWith("shapeless/") == shapeless).toList();
    }

    private static ItemStack fan(String category) {
        return AllBlocks.ENCASED_FAN.asStack()
            .setTranslatableName(Prompt.ID + ".recipe." + category + ".fan");
    }

    private static IDrawable icon(ItemStack machine, ItemStack detail) {
        return new DoubleItemIcon(machine, detail);
    }
}

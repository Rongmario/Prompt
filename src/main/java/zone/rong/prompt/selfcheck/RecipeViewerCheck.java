/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import mezz.jei.api.IRecipeRegistry;
import mezz.jei.api.IRecipesGui;
import mezz.jei.api.gui.IGuiIngredient;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.compat.jei.PromptJei;
import zone.rong.prompt.content.kinetics.crafter.RecipeGridHandler;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyItem;

/** Opens every page Prompt adds to HEI. Only touched when HEI is there. */
@SideOnly(Side.CLIENT)
final class RecipeViewerCheck {

    private static final int TICKS_A_SHOT = 10;

    /** Each page, and the fewest recipes it may hold. */
    private static final Map<String, Integer> PAGES = Map.ofEntries(
        Map.entry("milling", makeable(ProcessingRecipes.MILLING)),
        Map.entry("crushing", makeable(ProcessingRecipes.CRUSHING)),
        Map.entry("pressing", makeable(ProcessingRecipes.PRESSING)),
        Map.entry("fan_washing", makeable(ProcessingRecipes.SPLASHING)),
        Map.entry("fan_haunting", makeable(ProcessingRecipes.HAUNTING)),
        Map.entry("mixing", 1),
        Map.entry("automatic_shapeless", 1),
        Map.entry("packing", makeable(ProcessingRecipes.COMPACTING)),
        Map.entry("sawing", makeable(ProcessingRecipes.CUTTING)),
        Map.entry("sandpaper_polishing", makeable(ProcessingRecipes.POLISHING)),
        Map.entry("item_application", makeable(ProcessingRecipes.ITEM_APPLICATION)),
        Map.entry("deploying", makeable(ProcessingRecipes.DEPLOYING) + 1),
        Map.entry("spout_filling", makeable(ProcessingRecipes.FILLING) + 1),
        Map.entry("draining", makeable(ProcessingRecipes.EMPTYING) + 1),
        Map.entry("mechanical_crafting", RecipeGridHandler.RECIPES.size()),
        Map.entry("sequenced_assembly", makeable(ProcessingRecipes.SEQUENCED_ASSEMBLY)));

    private static final List<String> WITHOUT_MACHINE = List.of("item_application", "sequenced_assembly");

    private record Shot(String name, Runnable open) {}

    private static final List<Shot> SHOTS = new ArrayList<>();

    private RecipeViewerCheck() {}

    /** True once the last page has been photographed. */
    static boolean tick(Minecraft mc, int ticks, List<String> failures) {
        if (ticks == 1) {
            if (PromptJei.runtime == null) {
                failures.add("HEI never loaded the recipe pages");
                return true;
            }
            read(failures);
            prepare();
            return false;
        }
        int shot = (ticks - 2) / TICKS_A_SHOT;
        if (shot == SHOTS.size()) {
            mc.displayGuiScreen(null);
            return true;
        }
        int step = (ticks - 2) % TICKS_A_SHOT;
        if (step == 0) {
            SHOTS.get(shot).open.run();
        } else if (step == TICKS_A_SHOT - 1) {
            String name = "prompt-worldcheck-hei-" + SHOTS.get(shot).name + ".png";
            if (!(mc.currentScreen instanceof IRecipesGui)) {
                failures.add("no recipes open for " + name);
            }
            ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight,
                mc.getFramebuffer());
        }
        return false;
    }

    private static void prepare() {
        IRecipesGui gui = PromptJei.runtime.getRecipesGui();
        PAGES.keySet().stream().sorted().forEach(page -> SHOTS.add(
            new Shot(page, () -> gui.showCategories(List.of(Prompt.ID + ":" + page)))));
        IRecipeRegistry recipes = PromptJei.runtime.getRecipeRegistry();
        SHOTS.add(new Shot("heated", () -> gui.show(
            recipes.createFocus(IFocus.Mode.OUTPUT, AllItems.BRASS_INGOT.asStack()))));
        SHOTS.add(new Shot("superheated", () -> gui.show(
            recipes.createFocus(IFocus.Mode.INPUT, AllItems.BLAZE_CAKE.asStack()))));
        SHOTS.add(new Shot("fluid", () -> gui.show(recipes.createFocus(IFocus.Mode.OUTPUT,
            new FluidStack(AllFluids.CHOCOLATE, Fluid.BUCKET_VOLUME)))));
    }

    /** How many recipes have an item for every ingredient. No mod here adds osmium or tin ore. */
    private static int makeable(ProcessingRecipes recipes) {
        return (int) recipes.all().stream().filter(recipe -> recipe.getItemIngredients().stream()
            .allMatch(ingredient -> ingredient.getMatchingStacks().length > 0)).count();
    }

    private static void read(List<String> failures) {
        IRecipeRegistry recipes = PromptJei.runtime.getRecipeRegistry();
        PAGES.forEach((page, wanted) -> {
            IRecipeCategory<?> category = recipes.getRecipeCategory(Prompt.ID + ":" + page);
            if (category == null) {
                failures.add("HEI has no page for " + page);
                return;
            }
            if (category.getTitle().contains("recipe.")) {
                failures.add("the page for " + page + " is called " + category.getTitle());
            }
            if (recipes.getRecipeCatalysts(category).isEmpty() != WITHOUT_MACHINE.contains(page)) {
                failures.add("wrong machines on the page for " + page);
            }
            readRecipes(recipes, category, wanted, failures);
        });

        expectPage(recipes, IFocus.Mode.INPUT, new ItemStack(Items.IRON_INGOT), "pressing", failures);
        expectPage(recipes, IFocus.Mode.OUTPUT, AllBlocks.CRUSHING_WHEEL.asStack(), "mechanical_crafting",
            failures);
        expectPage(recipes, IFocus.Mode.OUTPUT, AllItems.PRECISION_MECHANISM.asStack(), "sequenced_assembly",
            failures);
        expectPage(recipes, IFocus.Mode.INPUT, AllBlocks.ENCASED_FAN.asStack(), "fan_washing", failures);

        TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
        for (Fluid fluid : List.of(AllFluids.HONEY, AllFluids.CHOCOLATE, AllFluids.TEA, AllFluids.MILK)) {
            if (atlas.getAtlasSprite(fluid.getStill().toString()) == atlas.getMissingSprite()) {
                failures.add("no texture for the fluid " + fluid.getName());
            }
        }

        for (Object listed : PromptJei.runtime.getIngredientFilter().getFilteredIngredients()) {
            if (listed instanceof ItemStack stack && (stack.getItem() instanceof SequencedAssemblyItem
                || stack.getItem() == AllItems.SHADOW_STEEL.get())) {
                failures.add("HEI lists " + stack);
            }
        }
    }

    private static <T extends IRecipeWrapper> void readRecipes(IRecipeRegistry recipes,
                                                               IRecipeCategory<T> category, int wanted,
                                                               List<String> failures) {
        List<T> wrappers = recipes.getRecipeWrappers(category);
        if (wrappers.size() < Math.max(1, wanted)) {
            failures.add(category.getUid() + " shows " + wrappers.size() + " recipes instead of " + wanted);
        }
        IFocus<ItemStack> focus = recipes.createFocus(IFocus.Mode.OUTPUT, new ItemStack(Items.STICK));
        for (T wrapper : wrappers) {
            IRecipeLayoutDrawable layout = recipes.createRecipeLayoutDrawable(category, wrapper, focus);
            if (layout == null) {
                failures.add(category.getUid() + " cannot lay out " + wrapper);
                continue;
            }
            Stream.<IGuiIngredient<?>>concat(layout.getItemStacks().getGuiIngredients().values().stream(),
                layout.getFluidStacks().getGuiIngredients().values().stream())
                .filter(slot -> slot.getAllIngredients().isEmpty())
                .forEach(slot -> failures.add(category.getUid() + " has an empty slot in " + wrapper));
        }
    }

    private static void expectPage(IRecipeRegistry recipes, IFocus.Mode mode, ItemStack stack, String page,
                                   List<String> failures) {
        if (recipes.getRecipeCategories(recipes.createFocus(mode, stack)).stream()
            .noneMatch(category -> category.getUid().equals(Prompt.ID + ":" + page))) {
            failures.add("looking up " + stack + " does not lead to " + page);
        }
    }
}

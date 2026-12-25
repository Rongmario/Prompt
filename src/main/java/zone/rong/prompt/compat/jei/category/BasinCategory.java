/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.processing.recipe.FluidIngredient;
import zone.rong.prompt.content.processing.recipe.HeatCondition;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.utility.PromptLang;

/** What a mixer or a press does in a basin. */
public final class BasinCategory extends PromptRecipeCategory<ProcessingRecipe> {

    public enum Kind {

        MIXING("mixing"), PACKING("packing"),
        /** Crafting recipes the mixer borrows. They never need heat, so the page has no bar for it. */
        AUTOMATIC_SHAPELESS("automatic_shapeless");

        private final String name;

        Kind(String name) {
            this.name = name;
        }
    }

    private final Kind kind;

    public BasinCategory(IGuiHelper gui, IDrawable icon, Kind kind) {
        super(gui, kind.name, 177, kind == Kind.AUTOMATIC_SHAPELESS ? 85 : 103, icon);
        this.kind = kind;
    }

    @Override
    protected void layout(ProcessingRecipe recipe, SlotLayout slots) {
        List<List<ItemStack>> items = condense(recipe.getItemIngredients());
        int inputs = items.size() + recipe.getFluidIngredients().size();
        int left = 17 + (inputs < 3 ? (3 - inputs) * 19 / 2 : 0);
        int slot = 0;
        for (List<ItemStack> options : items) {
            slots.input(left + slot % 3 * 19, 51 - slot / 3 * 19, options, null);
            slot++;
        }
        for (FluidIngredient fluid : recipe.getFluidIngredients()) {
            slots.fluidInput(left + slot % 3 * 19, 51 - slot / 3 * 19, fluid);
            slot++;
        }

        int outputs = recipe.getResults().size() + recipe.getFluidResults().size();
        slot = 0;
        for (ProcessingOutput result : recipe.getResults()) {
            slots.output(outputX(slot, outputs), 51 - slot / 2 * 19, result);
            slot++;
        }
        for (FluidStack fluid : recipe.getFluidResults()) {
            slots.fluidOutput(outputX(slot, outputs), 51 - slot / 2 * 19, fluid);
            slot++;
        }

        if (recipe.getRequiredHeat() != HeatCondition.NONE) {
            slots.shown(134, 81, AllBlocks.BLAZE_BURNER.asStack());
        }
        if (recipe.getRequiredHeat() == HeatCondition.SUPERHEATED) {
            slots.bareInput(153, 81, 1, List.of(AllItems.BLAZE_CAKE.asStack()));
        }
    }

    /** Pairs stand side by side, and an odd one at the end is centred. */
    private static int outputX(int slot, int outputs) {
        return outputs % 2 != 0 && slot == outputs - 1 ? 142 : slot % 2 == 0 ? 132 : 151;
    }

    /** A recipe lists an ingredient once for each item it takes. Here the slot carries the count. */
    private static List<List<ItemStack>> condense(List<Ingredient> ingredients) {
        List<ItemStack[]> seen = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        ingredients:
        for (Ingredient ingredient : ingredients) {
            ItemStack[] stacks = ingredient.getMatchingStacks();
            for (int i = 0; i < seen.size(); i++) {
                if (Arrays.equals(seen.get(i), stacks, (a, b) -> ItemStack.areItemStacksEqual(a, b) ? 0 : 1)) {
                    counts.set(i, counts.get(i) + 1);
                    continue ingredients;
                }
            }
            seen.add(stacks);
            counts.add(1);
        }
        List<List<ItemStack>> condensed = new ArrayList<>();
        for (int i = 0; i < seen.size(); i++) {
            int count = counts.get(i);
            condensed.add(Arrays.stream(seen.get(i))
                .map(stack -> ItemHandlerHelper.copyStackWithSize(stack, count)).toList());
        }
        return condensed;
    }

    @Override
    protected void draw(ProcessingRecipe recipe, Minecraft minecraft) {
        HeatCondition heat = recipe.getRequiredHeat();
        boolean heated = heat != HeatCondition.NONE;
        int rows = (1 + recipe.getFluidResults().size() + recipe.getResults().size()) / 2;
        if (rows <= 2) {
            AllGuiTextures.JEI_DOWN_ARROW.render(136, 51 - 19 * rows);
        }
        (heated ? AllGuiTextures.JEI_LIGHT : AllGuiTextures.JEI_SHADOW).render(81, heated ? 88 : 68);

        if (this.kind != Kind.AUTOMATIC_SHAPELESS) {
            (heated ? AllGuiTextures.JEI_HEAT_BAR : AllGuiTextures.JEI_NO_HEAT_BAR).render(4, 80);
            minecraft.fontRenderer.drawString(PromptLang.translateDirect("recipe.heat_requirement."
                + heat.name().toLowerCase(Locale.ROOT)).getUnformattedText(), 9, 86, switch (heat) {
                    case NONE -> 0xFFFFFF;
                    case HEATED -> 0xE88300;
                    case SUPERHEATED -> 0x5C93E8;
                });
        }

        if (heated) {
            AnimatedMachines.blazeBurner(91, 55);
        }
        if (this.kind == Kind.PACKING) {
            AnimatedMachines.press(91, 34, true, 0);
        } else {
            AnimatedMachines.mixer(91, 34);
        }
    }
}

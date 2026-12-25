/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiIngredientGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IIngredientType;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.processing.recipe.FluidIngredient;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The slots of one recipe, placed by the corner of the item in them.
 *
 * <p>HEI asks what a recipe takes and gives apart from where that is drawn. Both are read from here.
 */
public final class SlotLayout {

    private static final IDrawable SLOT = slot(AllGuiTextures.JEI_SLOT);

    private static final IDrawable CHANCE_SLOT = slot(AllGuiTextures.JEI_CHANCE_SLOT);

    private enum Role {

        INPUT, OUTPUT,
        /** Seen in the recipe but not found by looking the item up. */
        SHOWN
    }

    private record Slot<T>(Role role, int x, int y, float scale, List<T> options,
                           @Nullable IDrawable background, @Nullable String note) {}

    private final List<Slot<ItemStack>> items = new ArrayList<>();
    private final List<Slot<FluidStack>> fluids = new ArrayList<>();

    public void input(int x, int y, Ingredient ingredient) {
        this.input(x, y, Arrays.asList(ingredient.getMatchingStacks()), null);
    }

    public void input(int x, int y, List<ItemStack> options, @Nullable String note) {
        this.items.add(new Slot<>(Role.INPUT, x, y, 1, options, SLOT, note));
    }

    /** An input whose slot the category draws itself. */
    public void bareInput(int x, int y, float scale, List<ItemStack> options) {
        this.items.add(new Slot<>(Role.INPUT, x, y, scale, options, null, null));
    }

    public void shown(int x, int y, ItemStack stack) {
        this.items.add(new Slot<>(Role.SHOWN, x, y, 1, List.of(stack), null, null));
    }

    public void output(int x, int y, ProcessingOutput output) {
        float chance = output.chance();
        this.output(x, y, output.stack(), chance == 1 ? null
            : chance(chance < 0.01F ? "<1" : String.valueOf((int) (chance * 100))));
    }

    /** The note is about the chance, so a slot with one is drawn as a chance slot. */
    public void output(int x, int y, ItemStack stack, @Nullable String note) {
        this.items.add(new Slot<>(Role.OUTPUT, x, y, 1, List.of(stack),
            note == null ? SLOT : CHANCE_SLOT, note));
    }

    /** Results in two columns, filled from the bottom up. */
    public void outputPairs(int x, int y, List<ProcessingOutput> outputs) {
        for (int i = 0; i < outputs.size(); i++) {
            this.output(x + i % 2 * 19, y - i / 2 * 19, outputs.get(i));
        }
    }

    public void fluidInput(int x, int y, FluidIngredient ingredient) {
        this.fluids.add(new Slot<>(Role.INPUT, x, y, 1, stacks(ingredient), SLOT, null));
    }

    public void fluidOutput(int x, int y, FluidStack stack) {
        this.fluids.add(new Slot<>(Role.OUTPUT, x, y, 1, List.of(stack), SLOT, null));
    }

    public static List<FluidStack> stacks(FluidIngredient ingredient) {
        List<FluidStack> stacks = ingredient.fluids().stream()
            .map(name -> FluidRegistry.getFluidStack(name, ingredient.amount()))
            .filter(Objects::nonNull).toList();
        stacks.forEach(stack -> stack.tag = ingredient.nbt());
        return stacks;
    }

    public static String chance(String percent) {
        return TextFormatting.GOLD
            + PromptLang.translateDirect("recipe.processing.chance", percent).getUnformattedText();
    }

    public static String notConsumed() {
        return TextFormatting.GOLD
            + PromptLang.translateDirect("recipe.deploying.not_consumed").getUnformattedText();
    }

    /** False when an ingredient names something that no installed mod provides. */
    boolean canBeFilled() {
        return this.items.stream().noneMatch(slot -> slot.options.isEmpty())
            && this.fluids.stream().noneMatch(slot -> slot.options.isEmpty());
    }

    void describe(IIngredients ingredients) {
        describe(ingredients, VanillaTypes.ITEM, this.items);
        describe(ingredients, VanillaTypes.FLUID, this.fluids);
    }

    private static <T> void describe(IIngredients ingredients, IIngredientType<T> type, List<Slot<T>> slots) {
        ingredients.setInputLists(type, options(slots, Role.INPUT));
        ingredients.setOutputLists(type, options(slots, Role.OUTPUT));
    }

    private static <T> List<List<T>> options(List<Slot<T>> slots, Role role) {
        return slots.stream().filter(slot -> slot.role == role).map(Slot::options).toList();
    }

    void place(IRecipeLayout layout) {
        for (int i = 0; i < this.items.size(); i++) {
            Slot<ItemStack> slot = this.items.get(i);
            if (slot.scale == 1) {
                layout.getItemStacks().init(i, slot.role != Role.OUTPUT, slot.x - 1, slot.y - 1);
            } else {
                int size = (int) (16 * slot.scale);
                layout.getItemStacks().init(i, slot.role != Role.OUTPUT, new ScaledItemRenderer(slot.scale),
                    slot.x, slot.y, size, size, 0, 0);
            }
        }
        fill(layout.getItemStacks(), this.items);

        for (int i = 0; i < this.fluids.size(); i++) {
            Slot<FluidStack> slot = this.fluids.get(i);
            int amount = slot.options.isEmpty() ? 1 : slot.options.get(0).amount;
            layout.getFluidStacks().init(i, slot.role != Role.OUTPUT, slot.x, slot.y, 16, 16, amount, false,
                null);
        }
        fill(layout.getFluidStacks(), this.fluids);
    }

    private static <T> void fill(IGuiIngredientGroup<T> group, List<Slot<T>> slots) {
        for (int i = 0; i < slots.size(); i++) {
            Slot<T> slot = slots.get(i);
            group.set(i, slot.options);
            if (slot.background != null) {
                group.setBackground(i, slot.background);
            }
        }
        group.addTooltipCallback((index, input, ingredient, tooltip) -> {
            String note = slots.get(index).note;
            if (note != null) {
                tooltip.add(1, note);
            }
        });
    }

    private static IDrawable slot(AllGuiTextures texture) {
        return new IDrawable() {

            @Override
            public int getWidth() {
                return texture.getWidth();
            }

            @Override
            public int getHeight() {
                return texture.getHeight();
            }

            @Override
            public void draw(Minecraft minecraft, int xOffset, int yOffset) {
                texture.render(xOffset, yOffset);
            }
        };
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.Arrays;
import java.util.List;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyItem;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyRecipe;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyRecipe.Step;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.utility.PromptLang;

public final class SequencedAssemblyCategory extends PromptRecipeCategory<SequencedAssemblyRecipe> {

    private static final String[] NUMERALS = { "I", "II", "III", "IV", "V", "VI", "-" };

    private static final int WIDTH = 180;

    private static final int STEP_WIDTH = 25;

    private static final int STEP_SPACING = 28;

    public SequencedAssemblyCategory(IGuiHelper gui, IDrawable icon) {
        super(gui, "sequenced_assembly", WIDTH, 115, icon);
    }

    /** The first result is what the assembly is for, and any others are scrap. */
    private static float chance(SequencedAssemblyRecipe recipe) {
        float total = 0;
        for (ProcessingOutput result : recipe.getResults()) {
            total += result.chance();
        }
        return recipe.getResults().get(0).chance() / total;
    }

    private static String describeChance(float chance) {
        return SlotLayout.chance(chance < 0.01F ? "<1" : chance > 0.99F ? ">99"
            : String.valueOf(Math.round(chance * 100)));
    }

    /** Makes room for the scrap beside the result. */
    private static int shift(SequencedAssemblyRecipe recipe) {
        return chance(recipe) == 1 ? 0 : -7;
    }

    private static int firstStep(SequencedAssemblyRecipe recipe) {
        return (WIDTH - recipe.getSequence().size() * STEP_SPACING + STEP_SPACING - STEP_WIDTH) / 2;
    }

    @Override
    protected void layout(SequencedAssemblyRecipe recipe, SlotLayout slots) {
        int shift = shift(recipe);
        float chance = chance(recipe);
        slots.input(27 + shift, 91, recipe.getItemIngredients().get(0));
        slots.output(132 + shift, 91, recipe.getResults().get(0).stack(),
            chance == 1 ? null : describeChance(chance));

        int x = firstStep(recipe) + 4;
        for (Step step : recipe.getSequence()) {
            ProcessingRecipe work = step.recipe();
            if (step.type() == ProcessingRecipes.DEPLOYING) {
                slots.input(x, 15, Arrays.asList(work.getItemIngredients().get(1).getMatchingStacks()),
                    work.shouldKeepHeldItem() ? SlotLayout.notConsumed() : null);
            } else if (step.type() == ProcessingRecipes.FILLING) {
                slots.fluidInput(x, 15, work.getFluidIngredients().get(0));
            }
            x += STEP_SPACING;
        }
    }

    @Override
    protected void draw(SequencedAssemblyRecipe recipe, Minecraft minecraft) {
        FontRenderer font = minecraft.fontRenderer;
        int shift = shift(recipe);
        AllGuiTextures.JEI_LONG_ARROW.render(52 + shift, 94);
        if (chance(recipe) != 1) {
            AllGuiTextures.JEI_CHANCE_SLOT.render(150 + shift, 90);
            String unknown = TextFormatting.BOLD + "?";
            font.drawStringWithShadow(unknown, 158 + shift - font.getStringWidth(unknown) / 2, 95, 0xEFEFEF);
        }
        if (recipe.getLoops() > 1) {
            GlStateManager.enableBlend();
            AllIcons.I_SEQ_REPEAT.render(65 + shift, 99);
            font.drawString("x" + recipe.getLoops(), 81 + shift, 104, 0x888888);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(firstStep(recipe), 0, 0);
        List<Step> sequence = recipe.getSequence();
        for (int i = 0; i < sequence.size(); i++) {
            String numeral = NUMERALS[Math.min(i, NUMERALS.length - 1)];
            font.drawString(numeral, (STEP_WIDTH - font.getStringWidth(numeral)) / 2, 2, 0x888888);
            GlStateManager.pushMatrix();
            drawStep(sequence.get(i), i);
            GlStateManager.popMatrix();
            GlStateManager.translate(STEP_SPACING, 0, 0);
        }
        GlStateManager.popMatrix();
    }

    private static void drawStep(Step step, int index) {
        if (step.type() == ProcessingRecipes.PRESSING) {
            GlStateManager.translate(-5, 50, 0);
            GlStateManager.scale(0.6F, 0.6F, 0.6F);
            AnimatedMachines.press(12, 0, false, index);
        } else if (step.type() == ProcessingRecipes.CUTTING) {
            GlStateManager.translate(0, 51.5F, 0);
            GlStateManager.scale(0.6F, 0.6F, 0.6F);
            AnimatedMachines.saw(12, 30);
        } else {
            GlStateManager.translate(-7, 50, 0);
            GlStateManager.scale(0.75F, 0.75F, 0.75F);
            if (step.type() == ProcessingRecipes.FILLING) {
                AnimatedMachines.spout(12, 0,
                    SlotLayout.stacks(step.recipe().getFluidIngredients().get(0)).get(0), index);
            } else {
                AnimatedMachines.deployer(12, 0, index);
            }
        }
    }

    @Override
    protected List<String> getTooltip(SequencedAssemblyRecipe recipe, int mouseX, int mouseY) {
        float chance = chance(recipe);
        if (chance != 1 && mouseX >= 143 && mouseX < 161 && mouseY >= 90 && mouseY < 108) {
            return List.of(PromptLang.translateDirect("recipe.assembly.junk").getUnformattedText(),
                describeChance(1 - chance));
        }
        if (recipe.getLoops() > 1 && mouseX >= 48 && mouseX < 113 && mouseY >= 92 && mouseY < 116) {
            return List.of(PromptLang.translateDirect("recipe.assembly.repeat", recipe.getLoops())
                .getUnformattedText());
        }
        int x = mouseX - firstStep(recipe);
        int index = x / STEP_SPACING;
        if (mouseY > 5 && mouseY < 84 && x >= 0 && index < recipe.getSequence().size()
            && x % STEP_SPACING < STEP_WIDTH) {
            return List.of(
                PromptLang.translateDirect("recipe.assembly.step", index + 1).getUnformattedText(),
                TextFormatting.DARK_GREEN + SequencedAssemblyItem.describe(recipe.getSequence().get(index)));
        }
        return List.of();
    }
}

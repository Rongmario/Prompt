/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.utility.PromptLang;

/** An item in the middle of a sequenced assembly. Its bar shows how far along it is. */
public class SequencedAssemblyItem extends Item {

    private static final int BAR_START = 0xFFC074;
    private static final int BAR_END = 0x46FFE0;

    public SequencedAssemblyItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return true;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1 - SequencedAssemblyRecipe.getProgress(stack);
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        float progress = SequencedAssemblyRecipe.getProgress(stack);
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float start = BAR_START >> shift & 0xFF;
            float end = BAR_END >> shift & 0xFF;
            color |= MathHelper.floor(start + (end - start) * progress) << shift;
        }
        return color;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        SequencedAssemblyRecipe recipe = SequencedAssemblyRecipe.inProgress(stack);
        if (recipe == null) {
            return;
        }
        int length = recipe.getSequence().size();
        int done = SequencedAssemblyRecipe.getStep(stack);
        int total = length * recipe.getLoops();
        tooltip.add("");
        tooltip.add(TextFormatting.GRAY
            + PromptLang.translateDirect("recipe.sequenced_assembly").getFormattedText());
        tooltip.add(TextFormatting.DARK_GRAY
            + PromptLang.translateDirect("recipe.assembly.progress", done, total).getFormattedText());
        for (int ahead = 0; ahead < Math.min(length, total - done); ahead++) {
            String step = describe(recipe.getSequence().get((done + ahead) % length));
            tooltip.add(ahead == 0
                ? TextFormatting.AQUA
                    + PromptLang.translateDirect("recipe.assembly.next", step).getFormattedText()
                : TextFormatting.DARK_AQUA + "-> " + step);
        }
    }

    @SideOnly(Side.CLIENT)
    public static String describe(SequencedAssemblyRecipe.Step step) {
        ProcessingRecipe recipe = step.recipe();
        if (step.type() == ProcessingRecipes.DEPLOYING) {
            ItemStack[] applied = recipe.getItemIngredients().get(1).getMatchingStacks();
            return PromptLang.translateDirect("recipe.assembly.deploying_item",
                applied.length == 0 ? "" : applied[0].getDisplayName()).getUnformattedText();
        }
        if (step.type() == ProcessingRecipes.FILLING) {
            return PromptLang.translateDirect("recipe.assembly.spout_filling_fluid",
                recipe.getFluidIngredients().get(0).fluids().stream()
                    .map(name -> FluidRegistry.getFluidStack(name, 1)).filter(Objects::nonNull)
                    .findFirst().map(FluidStack::getLocalizedName).orElse("")).getUnformattedText();
        }
        return PromptLang.translateDirect(step.type() == ProcessingRecipes.CUTTING
            ? "recipe.assembly.cutting" : "recipe.assembly.pressing").getUnformattedText();
    }
}

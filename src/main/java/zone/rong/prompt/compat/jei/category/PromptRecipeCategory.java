/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import java.util.List;

import javax.annotation.Nullable;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * One page of machine recipes. The sizes and positions in the categories are Create's.
 *
 * @param <R> the recipe it shows
 */
public abstract class PromptRecipeCategory<R> implements IRecipeCategory<PromptRecipeCategory.Wrapper<R>> {

    private final String name;
    private final IDrawable background;
    private final IDrawable icon;

    protected PromptRecipeCategory(IGuiHelper gui, String name, int width, int height, IDrawable icon) {
        this.name = name;
        this.background = gui.createBlankDrawable(width, height);
        this.icon = icon;
    }

    protected abstract void layout(R recipe, SlotLayout slots);

    /** Draws under the slots, from the corner of the recipe. */
    protected abstract void draw(R recipe, Minecraft minecraft);

    /** For the parts of {@link #draw} that are not slots. */
    protected List<String> getTooltip(R recipe, int mouseX, int mouseY) {
        return List.of();
    }

    /** Null for a recipe nobody can make, such as crushing an ore that no installed mod adds. */
    public final @Nullable Wrapper<R> wrap(R recipe) {
        SlotLayout slots = new SlotLayout();
        this.layout(recipe, slots);
        return slots.canBeFilled() ? new Wrapper<>(this, recipe, slots) : null;
    }

    @Override
    public final String getUid() {
        return Prompt.ID + ":" + this.name;
    }

    @Override
    public final String getTitle() {
        return PromptLang.translateDirect("recipe." + this.name).getUnformattedText();
    }

    @Override
    public final String getModName() {
        return "@{MOD_NAME}";
    }

    @Override
    public final IDrawable getBackground() {
        return this.background;
    }

    @Override
    public final IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public final void setRecipe(IRecipeLayout layout, Wrapper<R> wrapper, IIngredients ingredients) {
        wrapper.slots.place(layout);
    }

    public record Wrapper<R>(PromptRecipeCategory<R> category, R recipe, SlotLayout slots)
        implements IRecipeWrapper {

        @Override
        public void getIngredients(IIngredients ingredients) {
            this.slots.describe(ingredients);
        }

        @Override
        public void drawInfo(Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
            GlStateManager.enableBlend();
            this.category.draw(this.recipe, minecraft);
        }

        @Override
        public List<String> getTooltipStrings(int mouseX, int mouseY) {
            return this.category.getTooltip(this.recipe, mouseX, mouseY);
        }
    }
}

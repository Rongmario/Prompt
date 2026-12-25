/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;

/** Text under Create's own keys. */
public final class PromptLang extends Lang {

    private PromptLang() {}

    /** A lone translated component, for where a {@link LangBuilder} has nothing else to add. */
    public static MutableComponent translateDirect(String key, Object... args) {
        return Component.translatable(Prompt.ID + "." + key, LangBuilder.resolveBuilders(args));
    }

    public static List<MutableComponent> translatedOptions(String prefix, String... keys) {
        List<MutableComponent> options = new ArrayList<>(keys.length);
        for (String key : keys) {
            options.add(translateDirect(prefix == null ? key : prefix + "." + key));
        }
        return options;
    }

    public static LangBuilder builder() {
        return new LangBuilder(Prompt.ID);
    }

    public static LangBuilder blockName(IBlockState state) {
        return builder().add(Component.translatable(state.getBlock().getTranslationKey() + ".name"));
    }

    /** A literal, because a 1.12.2 item can work its name out from the stack without any key. */
    public static LangBuilder itemName(ItemStack stack) {
        return text(stack.getDisplayName());
    }

    /** A literal for the same reason as {@link #itemName}. */
    public static LangBuilder fluidName(FluidStack stack) {
        return text(stack.getLocalizedName());
    }

    public static LangBuilder number(double d) {
        return text(LangNumberFormat.format(d));
    }

    public static LangBuilder translate(String langKey, Object... args) {
        return builder().translate(langKey, args);
    }

    /** The text of a key, a colon and what it is set to. */
    public static LangBuilder labelled(String langKey, Object value) {
        return translate("generic.labelled", translateDirect(langKey), value);
    }

    public static MutableComponent direction(EnumFacing facing) {
        return translateDirect("direction." + facing.getName());
    }

    public static LangBuilder text(String text) {
        return builder().text(text);
    }
}

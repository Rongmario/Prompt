/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import net.minecraft.init.Bootstrap;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.backport.text.Style;
import zone.rong.prompt.backport.text.TextColors;

public final class TextSelfCheck {

    private TextSelfCheck() {}

    static void run() {
        Bootstrap.register();
        literals();
        vanillaInterop();
        styles();
        copies();
        colors();
        wrapping();
    }

    private static void literals() {
        assert "cogwheel".equals(Component.literal("cogwheel").getString());
        assert Component.empty().getString().isEmpty();
        assert Component.nullToEmpty(null).getString().isEmpty();
        assert "x".equals(Component.nullToEmpty("x").getString());

        MutableComponent chained = Component.literal("a").append(" b").append(Component.literal(" c"));
        assert "a b c".equals(chained.getString()) : chained.getString();
    }

    /** The whole point of extending vanilla's types: a cast or instanceof somewhere still works. */
    private static void vanillaInterop() {
        assert Component.literal("x") instanceof TextComponentString;
        assert Component.translatable("key") instanceof TextComponentTranslation;
        assert Component.literal("x") instanceof ITextComponent;

        ITextComponent asVanilla = Component.literal("x");
        assert "x".equals(asVanilla.getUnformattedText());
    }

    private static void styles() {
        MutableComponent component = Component.literal("x");
        assert component.style().isEmpty();

        component.withStyle(TextFormatting.GRAY);
        assert component.style().rgb() == TextColors.rgbOf(TextFormatting.GRAY);
        // The vanilla view has to follow, or vanilla rendering shows an unstyled string.
        assert component.getStyle().getColor() == TextFormatting.GRAY;

        component.withStyle(TextFormatting.BOLD, TextFormatting.ITALIC);
        assert Boolean.TRUE.equals(component.style().bold());
        assert Boolean.TRUE.equals(component.style().italic());
        assert component.style().rgb() == TextColors.rgbOf(TextFormatting.GRAY) : "a format must not clear the colour";

        // The lambda form, which is how Create reaches exact RGB.
        component.withStyle(style -> style.withColor(0x5391E1).withItalic(false));
        assert component.style().rgb() == 0x5391E1;
        assert Boolean.FALSE.equals(component.style().italic());

        component.withStyle(TextFormatting.RESET);
        assert component.style().isEmpty() : "reset clears everything";

        // Style is immutable, so a shared EMPTY cannot be scribbled on.
        Style derived = Style.EMPTY.withColor(0xFF0000);
        assert Style.EMPTY.rgb() == null : "Style.EMPTY was mutated";
        assert derived.rgb() == 0xFF0000;
    }

    private static void copies() {
        MutableComponent original = Component.literal("base")
            .withStyle(TextFormatting.GOLD)
            .append(" tail");

        MutableComponent copy = original.copy();
        assert "base tail".equals(copy.getString());
        assert copy.style().equals(original.style());
        copy.append(" more");
        assert "base tail".equals(original.getString()) : "copy has to be independent";

        MutableComponent plain = original.plainCopy();
        assert "base".equals(plain.getString()) : "plainCopy drops siblings";
        assert plain.style().isEmpty() : "plainCopy drops the style";

        // Vanilla formats a sibling from its copy, so the copy has to inherit as the sibling does.
        String formatted = original.getFormattedText();
        assert "\u00a76base\u00a7r\u00a76 tail\u00a7r".equals(formatted) : formatted;

        // createCopy is what vanilla calls, and it has to stay in our hierarchy.
        assert original.createCopy() instanceof MutableComponent : "a vanilla copy fell out of the hierarchy";

        MutableComponent translated = Component.translatable("key", 1, "two").withStyle(TextFormatting.RED);
        assert translated.copy().style().equals(translated.style());
        assert translated.copy() instanceof TextComponentTranslation;
    }

    private static void colors() {
        for (TextFormatting format : TextFormatting.values()) {
            if (!format.isColor()) {
                continue;
            }
            // Every named colour has to survive the round trip, or withStyle(GRAY) would drift.
            assert TextColors.nearest(TextColors.rgbOf(format)) == format : format.name();
        }
        assert TextColors.nearest(0x000001) == TextFormatting.BLACK;
        assert TextColors.nearest(0xFEFEFE) == TextFormatting.WHITE;
    }

    private static void wrapping() {
        ITextComponent vanilla = new TextComponentString("from vanilla");
        vanilla.getStyle().setColor(TextFormatting.AQUA);

        MutableComponent wrapped = Component.wrap(vanilla);
        assert "from vanilla".equals(wrapped.getString()) : wrapped.getString();
        assert wrapped.style().rgb() == TextColors.rgbOf(TextFormatting.AQUA);
        assert Component.wrap(wrapped) == wrapped : "wrapping one of ours is a no-op";
    }
}

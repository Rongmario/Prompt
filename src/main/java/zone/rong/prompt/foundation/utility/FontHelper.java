/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

import com.google.common.base.Strings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.backport.text.Style;

/**
 * Wraps text and lights up what stands between underscores. Mirrors Catnip's {@code FontHelper}.
 */
@SideOnly(Side.CLIENT)
public final class FontHelper {

    public static final int MAX_WIDTH_PER_LINE = 200;

    private FontHelper() {}

    public static List<MutableComponent> cutStringTextComponent(String text, Palette palette) {
        return cutTextComponent(text, palette.primary(), palette.highlight(), 0);
    }

    public static List<MutableComponent> cutTextComponent(ITextComponent text, Palette palette) {
        return cutTextComponent(text.getUnformattedText(), palette.primary(), palette.highlight(), 0);
    }

    public static List<MutableComponent> cutTextComponent(String text, Style primary, Style highlight,
                                                          int indent) {
        List<MutableComponent> formatted = new ArrayList<>();
        boolean highlighted = false;
        for (String line : wrap(text)) {
            MutableComponent component = Component.literal(Strings.repeat(" ", indent));
            for (String part : line.split("_")) {
                component.append(Component.literal(part).withStyle(highlighted ? highlight : primary));
                highlighted = !highlighted;
            }
            formatted.add(component);

            // The last part of a line and the first of the next are one stretch of text.
            highlighted = !highlighted;
        }
        return formatted;
    }

    /** Breaks where the language allows it. A word wider than a line gets one to itself. */
    private static List<String> wrap(String text) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        BreakIterator words = BreakIterator.getLineInstance(MinecraftForgeClient.getLocale());
        words.setText(text);

        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int width = 0;
        int start = words.first();
        for (int end = words.next(); end != BreakIterator.DONE; start = end, end = words.next()) {
            String word = text.substring(start, end);
            int wordWidth = font.getStringWidth(word.replace("_", ""));
            if (width + wordWidth > MAX_WIDTH_PER_LINE) {
                if (width == 0) {
                    lines.add(word);
                    continue;
                }
                lines.add(line.toString());
                line.setLength(0);
                width = 0;
            }
            line.append(word);
            width += wordWidth;
        }
        if (width > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    public record Palette(Style primary, Style highlight) {

        public static final Palette STANDARD_CREATE =
            new Palette(Style.EMPTY.withColor(0xC9974C), Style.EMPTY.withColor(0xF1DD79));

        public static final Palette BLUE = ofColors(TextFormatting.BLUE, TextFormatting.AQUA);

        public static final Palette GREEN = ofColors(TextFormatting.DARK_GREEN, TextFormatting.GREEN);

        public static final Palette YELLOW = ofColors(TextFormatting.GOLD, TextFormatting.YELLOW);

        public static final Palette RED = ofColors(TextFormatting.DARK_RED, TextFormatting.RED);

        public static final Palette PURPLE =
            ofColors(TextFormatting.DARK_PURPLE, TextFormatting.LIGHT_PURPLE);

        public static final Palette GRAY = ofColors(TextFormatting.DARK_GRAY, TextFormatting.GRAY);

        public static final Palette ALL_GRAY = ofColors(TextFormatting.GRAY, TextFormatting.GRAY);

        public static final Palette GRAY_AND_BLUE = ofColors(TextFormatting.GRAY, TextFormatting.BLUE);

        public static final Palette GRAY_AND_WHITE = ofColors(TextFormatting.GRAY, TextFormatting.WHITE);

        public static final Palette GRAY_AND_GOLD = ofColors(TextFormatting.GRAY, TextFormatting.GOLD);

        public static final Palette GRAY_AND_RED = ofColors(TextFormatting.GRAY, TextFormatting.RED);

        public static Palette ofColors(TextFormatting primary, TextFormatting highlight) {
            return new Palette(Style.EMPTY.withColor(primary), Style.EMPTY.withColor(highlight));
        }
    }
}

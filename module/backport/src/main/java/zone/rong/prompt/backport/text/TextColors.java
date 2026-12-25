/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.text.TextFormatting;

/**
 * Maps between RGB and the sixteen {@link TextFormatting} colours 1.12.2's text renderer knows.
 * The values are vanilla's own, the same ones {@code FontRenderer} builds its colour table from.
 */
public final class TextColors {

    private static final Map<TextFormatting, Integer> RGB = new EnumMap<>(TextFormatting.class);

    static {
        RGB.put(TextFormatting.BLACK, 0x000000);
        RGB.put(TextFormatting.DARK_BLUE, 0x0000AA);
        RGB.put(TextFormatting.DARK_GREEN, 0x00AA00);
        RGB.put(TextFormatting.DARK_AQUA, 0x00AAAA);
        RGB.put(TextFormatting.DARK_RED, 0xAA0000);
        RGB.put(TextFormatting.DARK_PURPLE, 0xAA00AA);
        RGB.put(TextFormatting.GOLD, 0xFFAA00);
        RGB.put(TextFormatting.GRAY, 0xAAAAAA);
        RGB.put(TextFormatting.DARK_GRAY, 0x555555);
        RGB.put(TextFormatting.BLUE, 0x5555FF);
        RGB.put(TextFormatting.GREEN, 0x55FF55);
        RGB.put(TextFormatting.AQUA, 0x55FFFF);
        RGB.put(TextFormatting.RED, 0xFF5555);
        RGB.put(TextFormatting.LIGHT_PURPLE, 0xFF55FF);
        RGB.put(TextFormatting.YELLOW, 0xFFFF55);
        RGB.put(TextFormatting.WHITE, 0xFFFFFF);
    }

    private TextColors() {}

    /**
     * @return the colour's RGB, or white for a formatting code that is not a colour
     */
    public static int rgbOf(TextFormatting format) {
        Integer rgb = RGB.get(format);
        return rgb == null ? 0xFFFFFF : rgb;
    }

    /**
     * The closest of the sixteen colours, by squared distance in RGB. Not perceptually weighted,
     * which is enough for picking between sixteen well-separated values.
     */
    public static TextFormatting nearest(int rgb) {
        int red = rgb >> 16 & 0xFF;
        int green = rgb >> 8 & 0xFF;
        int blue = rgb & 0xFF;

        TextFormatting best = TextFormatting.WHITE;
        int bestDistance = Integer.MAX_VALUE;
        for (Map.Entry<TextFormatting, Integer> entry : RGB.entrySet()) {
            int candidate = entry.getValue();
            int deltaRed = red - (candidate >> 16 & 0xFF);
            int deltaGreen = green - (candidate >> 8 & 0xFF);
            int deltaBlue = blue - (candidate & 0xFF);
            int distance = deltaRed * deltaRed + deltaGreen * deltaGreen + deltaBlue * deltaBlue;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entry.getKey();
            }
        }
        return best;
    }
}

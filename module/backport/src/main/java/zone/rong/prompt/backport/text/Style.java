/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

/**
 * An immutable text style, as modern Minecraft's {@code Style} is. 1.12.2's own
 * {@link net.minecraft.util.text.Style} is mutable and carries a parent chain, which does not
 * survive being shared, so this is a separate type.
 *
 * <p>The colour is kept as exact RGB. 1.12.2's text renderer only understands the sixteen
 * {@link TextFormatting} colours, so {@link #toVanilla()} picks the nearest one. A renderer that
 * can do better, such as the one Catnip brings, reads {@link #rgb()} instead and loses nothing.
 */
public final class Style {

    public static final Style EMPTY = new Style(null, null, null, null, null, null, null, null);

    private final Integer rgb;
    private final Boolean bold;
    private final Boolean italic;
    private final Boolean underlined;
    private final Boolean strikethrough;
    private final Boolean obfuscated;
    private final ClickEvent clickEvent;
    private final HoverEvent hoverEvent;

    private Style(Integer rgb, Boolean bold, Boolean italic, Boolean underlined, Boolean strikethrough,
                  Boolean obfuscated, ClickEvent clickEvent, HoverEvent hoverEvent) {
        this.rgb = rgb;
        this.bold = bold;
        this.italic = italic;
        this.underlined = underlined;
        this.strikethrough = strikethrough;
        this.obfuscated = obfuscated;
        this.clickEvent = clickEvent;
        this.hoverEvent = hoverEvent;
    }

    /**
     * Reads a 1.12.2 style, resolving its parent chain. The colour comes back as the RGB of
     * whichever {@link TextFormatting} it names.
     */
    public static Style fromVanilla(net.minecraft.util.text.Style vanilla) {
        if (vanilla == null) {
            return EMPTY;
        }
        TextFormatting color = vanilla.getColor();
        return new Style(
            color == null ? null : TextColors.rgbOf(color),
            vanilla.getBold() ? Boolean.TRUE : null,
            vanilla.getItalic() ? Boolean.TRUE : null,
            vanilla.getUnderlined() ? Boolean.TRUE : null,
            vanilla.getStrikethrough() ? Boolean.TRUE : null,
            vanilla.getObfuscated() ? Boolean.TRUE : null,
            vanilla.getClickEvent(),
            vanilla.getHoverEvent());
    }

    public Integer rgb() {
        return this.rgb;
    }

    public Boolean bold() {
        return this.bold;
    }

    public Boolean italic() {
        return this.italic;
    }

    public Boolean underlined() {
        return this.underlined;
    }

    public Boolean strikethrough() {
        return this.strikethrough;
    }

    public Boolean obfuscated() {
        return this.obfuscated;
    }

    public ClickEvent clickEvent() {
        return this.clickEvent;
    }

    public HoverEvent hoverEvent() {
        return this.hoverEvent;
    }

    public boolean isEmpty() {
        return this == EMPTY || this.equals(EMPTY);
    }

    public Style withColor(int rgb) {
        return new Style(rgb, this.bold, this.italic, this.underlined, this.strikethrough,
            this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withColor(TextFormatting color) {
        return this.withColor(TextColors.rgbOf(color));
    }

    public Style withBold(Boolean bold) {
        return new Style(this.rgb, bold, this.italic, this.underlined, this.strikethrough,
            this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withItalic(Boolean italic) {
        return new Style(this.rgb, this.bold, italic, this.underlined, this.strikethrough,
            this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withUnderlined(Boolean underlined) {
        return new Style(this.rgb, this.bold, this.italic, underlined, this.strikethrough,
            this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withStrikethrough(Boolean strikethrough) {
        return new Style(this.rgb, this.bold, this.italic, this.underlined, strikethrough,
            this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withObfuscated(Boolean obfuscated) {
        return new Style(this.rgb, this.bold, this.italic, this.underlined, this.strikethrough,
            obfuscated, this.clickEvent, this.hoverEvent);
    }

    public Style withClickEvent(ClickEvent clickEvent) {
        return new Style(this.rgb, this.bold, this.italic, this.underlined, this.strikethrough,
            this.obfuscated, clickEvent, this.hoverEvent);
    }

    public Style withHoverEvent(HoverEvent hoverEvent) {
        return new Style(this.rgb, this.bold, this.italic, this.underlined, this.strikethrough,
            this.obfuscated, this.clickEvent, hoverEvent);
    }

    /**
     * Applies a formatting code. A colour replaces the colour, {@link TextFormatting#RESET} clears
     * everything, and the rest set their own flag, which is how modern Minecraft behaves.
     */
    public Style applyFormat(TextFormatting format) {
        return switch (format) {
            case RESET -> EMPTY;
            case BOLD -> this.withBold(Boolean.TRUE);
            case ITALIC -> this.withItalic(Boolean.TRUE);
            case UNDERLINE -> this.withUnderlined(Boolean.TRUE);
            case STRIKETHROUGH -> this.withStrikethrough(Boolean.TRUE);
            case OBFUSCATED -> this.withObfuscated(Boolean.TRUE);
            default -> this.withColor(format);
        };
    }

    public Style applyFormats(TextFormatting... formats) {
        Style style = this;
        for (TextFormatting format : formats) {
            style = style.applyFormat(format);
        }
        return style;
    }

    /**
     * The 1.12.2 style this one renders as. The colour is the nearest of the sixteen formatting
     * colours, see the class javadoc.
     */
    public net.minecraft.util.text.Style toVanilla() {
        net.minecraft.util.text.Style vanilla = new net.minecraft.util.text.Style();
        if (this.rgb != null) {
            vanilla.setColor(TextColors.nearest(this.rgb));
        }
        vanilla.setBold(this.bold);
        vanilla.setItalic(this.italic);
        vanilla.setUnderlined(this.underlined);
        vanilla.setStrikethrough(this.strikethrough);
        vanilla.setObfuscated(this.obfuscated);
        vanilla.setClickEvent(this.clickEvent);
        vanilla.setHoverEvent(this.hoverEvent);
        return vanilla;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Style style)) {
            return false;
        }
        return java.util.Objects.equals(this.rgb, style.rgb)
            && java.util.Objects.equals(this.bold, style.bold)
            && java.util.Objects.equals(this.italic, style.italic)
            && java.util.Objects.equals(this.underlined, style.underlined)
            && java.util.Objects.equals(this.strikethrough, style.strikethrough)
            && java.util.Objects.equals(this.obfuscated, style.obfuscated)
            && java.util.Objects.equals(this.clickEvent, style.clickEvent)
            && java.util.Objects.equals(this.hoverEvent, style.hoverEvent);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.rgb, this.bold, this.italic, this.underlined,
            this.strikethrough, this.obfuscated, this.clickEvent, this.hoverEvent);
    }

    @Override
    public String toString() {
        return "Style[rgb=" + (this.rgb == null ? "none" : String.format("#%06X", this.rgb & 0xFFFFFF))
            + ", bold=" + this.bold + ", italic=" + this.italic + "]";
    }
}

/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.util.List;

import com.google.common.base.Strings;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;

/**
 * Strings translated, literal and numeric parts together into one component. Mirrors Catnip's
 * {@code LangBuilder}.
 *
 * <p>The first part is the root, so {@link #style} and {@link #color} reach every part added
 * without a colour of its own.
 */
public class LangBuilder {

    /** The width of a space in the default font, which goggle lines are indented by. */
    private static final float DEFAULT_SPACE_WIDTH = 4.0F;

    private final String namespace;

    private MutableComponent component;

    public LangBuilder(String namespace) {
        this.namespace = namespace;
    }

    public LangBuilder space() {
        return this.text(" ");
    }

    public LangBuilder newLine() {
        return this.text("\n");
    }

    /** The key goes without the namespace, and an argument can be another builder. */
    public LangBuilder translate(String langKey, Object... args) {
        return this.add(Component.translatable(this.namespace + "." + langKey, resolveBuilders(args)));
    }

    public LangBuilder text(String literalText) {
        return this.add(Component.literal(literalText));
    }

    public LangBuilder text(TextFormatting format, String literalText) {
        return this.add(Component.literal(literalText).withStyle(format));
    }

    public LangBuilder text(int color, String literalText) {
        return this.add(Component.literal(literalText).withStyle(style -> style.withColor(color)));
    }

    public LangBuilder add(LangBuilder otherBuilder) {
        return this.add(otherBuilder.component());
    }

    public LangBuilder add(ITextComponent part) {
        this.component = this.component == null ? Component.wrap(part) : this.component.append(part);
        return this;
    }

    /** Applies to every part added so far. */
    public LangBuilder style(TextFormatting format) {
        this.component().withStyle(format);
        return this;
    }

    /** Applies to every part added so far. */
    public LangBuilder color(int color) {
        this.component().withStyle(style -> style.withColor(color));
        return this;
    }

    public MutableComponent component() {
        if (this.component == null) {
            throw new IllegalStateException("No components were added to builder");
        }
        return this.component;
    }

    public String string() {
        return this.component().getString();
    }

    public void sendStatus(EntityPlayer player) {
        player.sendStatusMessage(this.component(), true);
    }

    public void sendChat(EntityPlayer player) {
        player.sendStatusMessage(this.component(), false);
    }

    public void addTo(List<? super MutableComponent> tooltip) {
        tooltip.add(this.component());
    }

    public void forGoggles(List<? super MutableComponent> tooltip) {
        this.forGoggles(tooltip, 0);
    }

    /** Client only, since the indent is measured in the player's font. */
    public void forGoggles(List<? super MutableComponent> tooltip, int indents) {
        float spaceWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(" ");
        int spaces = MathHelper.ceil(DEFAULT_SPACE_WIDTH * (4 + indents) / spaceWidth);
        tooltip.add(new LangBuilder(this.namespace).text(Strings.repeat(" ", spaces)).add(this)
            .component());
    }

    static Object[] resolveBuilders(Object[] args) {
        Object[] resolved = args.clone();
        for (int i = 0; i < resolved.length; i++) {
            if (resolved[i] instanceof LangBuilder builder) {
                resolved[i] = builder.component();
            }
        }
        return resolved;
    }
}

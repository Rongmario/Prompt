/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * {@code Component.translatable}. Extends vanilla's own translation component so the translation
 * and argument substitution stay vanilla's.
 */
public final class TranslatableComponent extends TextComponentTranslation implements MutableComponent {

    private Style style = Style.EMPTY;

    public TranslatableComponent(String key, Object... args) {
        super(key, args);
    }

    @Override
    public Style style() {
        return this.style;
    }

    @Override
    public MutableComponent withStyle(Style style) {
        this.style = style;
        super.setStyle(style.toVanilla());
        return this;
    }

    @Override
    public MutableComponent plainCopy() {
        return new TranslatableComponent(this.getKey(), this.getFormatArgs());
    }

    @Override
    public MutableComponent copy() {
        TranslatableComponent copy = new TranslatableComponent(this.getKey(), this.getFormatArgs());
        copy.withStyle(this.style);
        for (ITextComponent sibling : this.getSiblings()) {
            copy.appendSibling(sibling.createCopy());
        }
        return copy;
    }

    /** Keeps the parent style too, which vanilla resolves inherited colours through. */
    @Override
    public TextComponentTranslation createCopy() {
        TranslatableComponent copy = (TranslatableComponent) this.copy();
        copy.setStyle(this.getStyle().createShallowCopy());
        return copy;
    }
}

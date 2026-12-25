/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

/**
 * {@code Component.literal}. Extends vanilla's own string component so nothing downstream notices.
 */
public final class LiteralComponent extends TextComponentString implements MutableComponent {

    private Style style = Style.EMPTY;

    public LiteralComponent(String text) {
        super(text);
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
        return new LiteralComponent(this.getText());
    }

    @Override
    public MutableComponent copy() {
        LiteralComponent copy = new LiteralComponent(this.getText());
        copy.withStyle(this.style);
        for (ITextComponent sibling : this.getSiblings()) {
            copy.appendSibling(sibling.createCopy());
        }
        return copy;
    }

    /** Keeps the parent style too, which vanilla resolves inherited colours through. */
    @Override
    public TextComponentString createCopy() {
        LiteralComponent copy = (LiteralComponent) this.copy();
        copy.setStyle(this.getStyle().createShallowCopy());
        return copy;
    }
}

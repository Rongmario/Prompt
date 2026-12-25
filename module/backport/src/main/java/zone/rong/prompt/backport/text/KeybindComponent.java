/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentKeybind;

/**
 * {@code Component.keybind}, which renders as the key the player has bound to an action.
 */
public final class KeybindComponent extends TextComponentKeybind implements MutableComponent {

    private Style style = Style.EMPTY;

    public KeybindComponent(String keybind) {
        super(keybind);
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
        return new KeybindComponent(this.getKeybind());
    }

    @Override
    public MutableComponent copy() {
        KeybindComponent copy = new KeybindComponent(this.getKeybind());
        copy.withStyle(this.style);
        for (ITextComponent sibling : this.getSiblings()) {
            copy.appendSibling(sibling.createCopy());
        }
        return copy;
    }

    /** Keeps the parent style too, which vanilla resolves inherited colours through. */
    @Override
    public TextComponentKeybind createCopy() {
        KeybindComponent copy = (KeybindComponent) this.copy();
        copy.setStyle(this.getStyle().createShallowCopy());
        return copy;
    }
}

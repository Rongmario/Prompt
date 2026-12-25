/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import net.minecraft.util.text.ITextComponent;

/**
 * Modern Minecraft's {@code Component}, as an interface over 1.12.2's {@link ITextComponent}.
 *
 * <p>Because it extends {@link ITextComponent}, anything built here can be handed straight to
 * vanilla. The concrete classes extend vanilla's own component types, so an {@code instanceof}
 * check or a cast somewhere in vanilla still sees what it expects.
 *
 * <p>A component that came from vanilla is not one of ours. {@link #wrap(ITextComponent)} copies
 * one into this hierarchy when a ported call site needs to keep building on it.
 */
public interface Component extends ITextComponent {

    static MutableComponent literal(String text) {
        return new LiteralComponent(text);
    }

    static MutableComponent empty() {
        return new LiteralComponent("");
    }

    static MutableComponent nullToEmpty(String text) {
        return text == null ? empty() : literal(text);
    }

    static MutableComponent translatable(String key, Object... args) {
        return new TranslatableComponent(key, args);
    }

    static MutableComponent keybind(String key) {
        return new KeybindComponent(key);
    }

    /**
     * Copies a vanilla component into this hierarchy, including its style and siblings.
     * A component that is already one of ours is returned as it is.
     */
    static MutableComponent wrap(ITextComponent component) {
        if (component instanceof MutableComponent mutable) {
            return mutable;
        }
        MutableComponent copy = literal("").withStyle(Style.fromVanilla(component.getStyle()));
        copy.append(component);
        return copy;
    }

    /**
     * The translated text, with siblings and without formatting codes. Modern Minecraft's
     * {@code getString}.
     */
    default String getString() {
        return this.getUnformattedText();
    }

}

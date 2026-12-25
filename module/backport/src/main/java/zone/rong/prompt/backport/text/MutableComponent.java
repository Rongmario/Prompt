/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.text;

import java.util.function.UnaryOperator;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

/**
 * A {@link Component} that can still be built on. Every 1.12.2 component is mutable, so the
 * distinction modern Minecraft draws is kept only so ported call sites read unchanged.
 *
 * <p>Two differences from modern Minecraft, both forced by the method names 1.12.2 already uses on
 * {@link ITextComponent}: the style is read with {@link #style()} rather than {@code getStyle},
 * which returns the vanilla style, and it is replaced with {@link #withStyle(Style)} rather than
 * {@code setStyle}.
 */
public interface MutableComponent extends Component {

    /**
     * This component's own style, which is authoritative. {@link ITextComponent#getStyle()} returns
     * a lossy 1.12.2 view of it for vanilla rendering.
     */
    Style style();

    MutableComponent withStyle(Style style);

    /**
     * Same type and contents, with no style and no siblings.
     */
    MutableComponent plainCopy();

    /**
     * Same type and contents, with this component's style and siblings.
     */
    MutableComponent copy();

    default MutableComponent withStyle(UnaryOperator<Style> operator) {
        return this.withStyle(operator.apply(this.style()));
    }

    default MutableComponent withStyle(TextFormatting format) {
        return this.withStyle(this.style().applyFormat(format));
    }

    default MutableComponent withStyle(TextFormatting... formats) {
        return this.withStyle(this.style().applyFormats(formats));
    }

    default MutableComponent append(ITextComponent sibling) {
        this.appendSibling(sibling);
        return this;
    }

    default MutableComponent append(String text) {
        return this.append(Component.literal(text));
    }

}

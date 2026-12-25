/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

import java.util.List;

import net.minecraft.util.text.TextFormatting;

import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.utility.FontHelper;
import zone.rong.prompt.foundation.utility.PromptLang;

public final class TooltipHelper {

    private TooltipHelper() {}

    public static String makeProgressBar(int length, int filledLength) {
        return " " + "\u2588".repeat(filledLength) + "\u2592".repeat(length - filledLength) + " ";
    }

    /** A titled, wrapped note for the overlay. Client only. */
    public static void addHint(List<? super MutableComponent> tooltip, String hintKey) {
        PromptLang.translate(hintKey + ".title").style(TextFormatting.GOLD).forGoggles(tooltip);
        for (MutableComponent line : FontHelper.cutTextComponent(PromptLang.translateDirect(hintKey),
            FontHelper.Palette.GRAY_AND_WHITE)) {
            PromptLang.builder().add(line).forGoggles(tooltip);
        }
    }
}

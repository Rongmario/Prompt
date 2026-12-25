/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.utility.FontHelper;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

import zone.rong.prompt.foundation.item.TooltipHelper;
import zone.rong.prompt.foundation.utility.PromptLang;

/** A mover that says on its overlay why it could not assemble. */
public interface IDisplayAssemblyExceptions {

    @Nullable AssemblyException getLastAssemblyException();

    default void addExceptionToTooltip(List<ITextComponent> tooltip) {
        AssemblyException exception = this.getLastAssemblyException();
        if (exception == null) {
            return;
        }
        if (!tooltip.isEmpty()) {
            tooltip.add(Component.empty());
        }
        PromptLang.translate("gui.assembly.exception").style(TextFormatting.GOLD).forGoggles(tooltip);
        for (String line : exception.component.getUnformattedText().split("\n")) {
            for (MutableComponent cut : FontHelper.cutTextComponent(Component.literal(line),
                FontHelper.Palette.GRAY_AND_WHITE)) {
                PromptLang.builder().add(cut).forGoggles(tooltip);
            }
        }
    }
}

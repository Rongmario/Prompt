/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A block entity with something to say to a player wearing goggles. Only the client calls this.
 */
public interface IHaveGoggleInformation extends IHaveCustomOverlayIcon {

    /**
     * Adds lines to the overlay. Returns false when there is nothing to show.
     */
    boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking);

    default boolean containedFluidTooltip(List<ITextComponent> tooltip,
                                          @Nullable IFluidHandler handler) {
        if (handler == null || handler.getTankProperties().length == 0) {
            return false;
        }
        IFluidTankProperties[] tanks = handler.getTankProperties();
        LangBuilder mb = PromptLang.translate("generic.unit.millibuckets");
        PromptLang.translate("gui.goggles.fluid_container").forGoggles(tooltip);

        boolean empty = true;
        for (IFluidTankProperties tank : tanks) {
            FluidStack fluid = tank.getContents();
            if (fluid == null || fluid.amount == 0) {
                continue;
            }
            PromptLang.fluidName(fluid).style(TextFormatting.GRAY).forGoggles(tooltip, 1);
            PromptLang.builder()
                .add(PromptLang.number(fluid.amount).add(mb).style(TextFormatting.GOLD))
                .text(TextFormatting.GRAY, " / ")
                .add(PromptLang.number(tank.getCapacity()).add(mb).style(TextFormatting.DARK_GRAY))
                .forGoggles(tooltip, 1);
            empty = false;
        }

        if (tanks.length > 1) {
            if (empty) {
                tooltip.remove(tooltip.size() - 1);
            }
        } else if (empty) {
            PromptLang.translate("gui.goggles.fluid_container.capacity")
                .add(PromptLang.number(tanks[0].getCapacity()).add(mb).style(TextFormatting.GOLD))
                .style(TextFormatting.GRAY)
                .forGoggles(tooltip, 1);
        }
        return true;
    }
}

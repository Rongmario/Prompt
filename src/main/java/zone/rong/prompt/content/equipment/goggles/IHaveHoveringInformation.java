/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import java.util.List;

import net.minecraft.util.text.ITextComponent;

/**
 * A block entity with something to say to anyone looking at it. Only the client calls this.
 */
public interface IHaveHoveringInformation extends IHaveCustomOverlayIcon {

    /** Adds lines to the overlay. Returns false when there is nothing to show. */
    boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking);
}

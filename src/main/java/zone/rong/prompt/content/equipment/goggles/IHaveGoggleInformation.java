/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import java.util.List;

/**
 * A block entity with something to say to a player wearing goggles.
 */
public interface IHaveGoggleInformation {

    /**
     * Adds lines to the overlay. Returns false when there is nothing to show, which hides the
     * box entirely.
     */
    boolean addToGoggleTooltip(List<String> tooltip, boolean sneaking);
}

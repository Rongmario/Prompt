/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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

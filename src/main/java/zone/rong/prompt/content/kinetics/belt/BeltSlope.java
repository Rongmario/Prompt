/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt;

import java.util.Locale;

import net.minecraft.util.IStringSerializable;

/**
 * How a belt run is angled. Vertical and sideways runs carry nothing, they only pass rotation.
 */
public enum BeltSlope implements IStringSerializable {
    HORIZONTAL, UPWARD, DOWNWARD, VERTICAL, SIDEWAYS;

    private final String name = this.name().toLowerCase(Locale.ROOT);

    public boolean isDiagonal() {
        return this == UPWARD || this == DOWNWARD;
    }

    @Override
    public String getName() {
        return this.name;
    }
}
